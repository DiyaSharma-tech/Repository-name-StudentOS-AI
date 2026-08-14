# AI Mentor Module - Technical Report (Part 8)

## 1. Files created / modified

### Backend (Spring Boot, Java 21, Maven) - `backend/src/main/java/com/studentos/ai/`
| File | Purpose |
|---|---|
| `context/StudentAIContext.java` | Immutable snapshot of the student's real data (AI Identity, classroom progress, coding activity, roadmap, resume) used to ground every AI reply. |
| `context/StudentContextService.java` | Loads the context from the database with a bounded read (queries have `LIMIT`/`TOP` guards so large histories cannot bloat prompts). |
| `prompt/AIMentorPromptBuilder.java` | Builds the system prompt (role, data rules, JSON output contract, "never reveal scores", action whitelist) and the user prompt with conversation history. |
| `prompt/AIResponseValidator.java` | Parses and validates the AI reply. Never trusts provider output: answer must exist, category must be one of 7 known values, action types are checked against a fixed whitelist (max 3), so the model can never inject navigation targets (`javascript:`, arbitrary URLs). |
| `provider/AIProvider.java` | Provider interface (`generate`, `isEnabled`). |
| `provider/GeminiAIProvider.java` | Gemini REST client (used as last resort in the failover chain). |
| `provider/OpenAICompatibleAIProvider.java` | OpenAI-compatible chat completions client - reused for both Groq and OpenRouter. |
| `provider/FailoverAIProvider.java` | `@Primary` chain driver: tries providers in configured priority order, skips disabled ones, falls through on timeout/error, throws a clear 503 when all are down. |
| `provider/AIProviderConfig.java` | Builds the provider beans from `application.properties` (keys, base URLs, models, timeouts). |
| `entity/AIConversation.java` | Conversations (user, title, contextType). |
| `entity/AIMessage.java` | Messages (role USER/ASSISTANT/SYSTEM, content). |
| `entity/AIUsage.java` | Daily usage row (request_count, token_count, unique per user+date). |
| `repository/AIConversationRepository.java` | `findByIdAndUserId` (ownership enforced), list ordered by `updatedAt DESC`. |
| `repository/AIMessageRepository.java` | History queries with `LIMIT 20`, SYSTEM role filtered at query level. |
| `repository/AIUsageRepository.java` | Daily usage upsert + read. |
| `service/AIMentorService.java` | Chat engine: usage gate, conversation resolution (auto-create + auto title), contextType derivation, prompt building, provider call, validation, persistence, token accounting. |
| `service/AIUsageService.java` | Daily limit enforcement (configurable, 40 default) and usage recording. |
| `service/AIRecommendationService.java` | Deterministic rule-based next steps (dashboard + mentor page) - works offline. |
| `service/StudyPlanService.java` | **New:** deterministic daily study plan from real context; guarantees `sum(durationMinutes) <= availableMinutes` by construction. |
| `dto/*` | `AIMentorChatRequest` (conversationId, message, contextType), `AIMentorChatResponse` (conversationId, messageId, role, content, suggestedActions, category, usageToday, dailyLimit), `AICreateConversationRequest`, `AIConversationDTO`, `AIConversationDetailDTO`, `AIMessageDTO`, `AIRecommendationDTO`, `AIUsageDTO`, `StudyPlanRequest` (Jakarta-validated: availableMinutes 15-720, required), `StudyPlanResponse` (tasks with title/durationMinutes/reason). |
| `controller/AIController.java` | All REST endpoints (see section 3). |
| `com/studentos/security/SecurityConfig.java` | `/api/ai/**` registered as an authenticated route. |
| `resources/application.properties` | Provider keys/base-URLs/models/timeouts, `studentos.ai.mentor.daily-limit=40`, `studentos.ai.mentor.max-message-length=4000`, provider priority chain. |
| `db/schema.sql` | `ai_conversations`, `ai_messages`, `ai_usage` tables with ownership + date indexes. |

### Frontend (served from `backend/src/main/resources/static/`)
| File | Purpose |
|---|---|
| `ai-mentor.html` | Chat page: sidebar (conversation list + usage meter), chat window, quick chips, mobile drawer + backdrop. |
| `css/ai-mentor.css` | Full responsive styling; sidebar becomes an overlay drawer under 820px. |
| `js/ai-mentor.js` | Chat flow, `?q=` prefill, conversation list with Today/Yesterday/week/day grouping, smart auto-scroll (only when near bottom), markdown-lite renderer (HTML-escaped first, no raw innerHTML), textarea `maxlength` synced with backend limit. |
| `index.html`, `dashboard.html`, `roadmap.html`, `classroom.html`, `coding.html`, `profile.html`, `resume.html` | AI Mentor nav entry + dashboard widget; "Ask AI Mentor" links on the roadmap and resume pages open `/ai-mentor.html?q=...` with a prefilled question. |

### Tests
| File | Purpose |
|---|---|
| `scripts/e2e-ai-mentor.mjs` | 64 checks: auth, usage, limits, contextType (explicit + auto-derived), title replacement, conversation CRUD, cross-user isolation, provider-failover through a mock server, all-providers-down 503, study-plan invariants. |
| `scripts/mock-ai-server.mjs` | OpenAI-compatible mock provider (port 8083) for offline failover tests. |

## 2. Database
Tables added by Part 8 (schema applied via `apply-db.mjs`):

- `ai_conversations(id, user_id, title, context_type, created_at, updated_at)` - index on `(user_id, updated_at)` for the sidebar list.
- `ai_messages(id, conversation_id, role, content, created_at)` - index on `(conversation_id, created_at)`; SYSTEM rows (prompt snapshots) never leave the DB layer to the API.
- `ai_usage(user_id, request_date, request_count, token_count, ...)` - unique `(user_id, request_date)`, upserted per request.

Foreign keys cascade from conversations to messages; conversations are owner-scoped in every query.

## 3. REST API (all under `/api/ai`, JWT-authenticated)
| Endpoint | Purpose |
|---|---|
| `POST /api/ai/mentor/chat` | Send a message. Body: `{conversationId?, message, contextType?}`. Response: `{conversationId, messageId, role, content, suggestedActions, category, usageToday, dailyLimit}`. |
| `POST /api/ai/conversations` | Explicitly create a conversation (`{title?, contextType?}`); unknown contextType -> 400. |
| `GET /api/ai/conversations` | List own conversations, newest first, with latest-assistant-message preview. |
| `GET /api/ai/conversations/{id}` | Detail with chronological messages (SYSTEM hidden). |
| `DELETE /api/ai/conversations/{id}` | Delete own conversation (cascade). Foreign conversation -> 404 (not 403 - no existence leak). |
| `POST /api/ai/study-plan` | `{availableMinutes (15-720, required), goal?}` -> deterministic plan with `sum(duration) <= availableMinutes`. |
| `GET /api/ai/mentor/recommendations` | Deterministic next steps (max 5). |
| `GET /api/ai/mentor/usage` | `{usageToday, dailyLimit, remaining, enabled}`. |

## 4. Architecture
```
AIController -> AIMentorService -> StudentContextService (reads profile/classroom/coding/roadmap/resume)
                                   -> AIMentorPromptBuilder (system + user prompt with history)
                                   -> AIProvider (FailoverAIProvider @Primary)
                                        -> OpenAICompatibleAIProvider (Groq)  [free, primary]
                                        -> OpenAICompatibleAIProvider (OpenRouter) [optional]
                                        -> GeminiAIProvider  [last resort]
                                   -> AIResponseValidator (whitelist parse)
                                   -> repositories (persist) + AIUsageService (gate + record)
StudyPlanService and AIRecommendationService are deterministic (no provider needed).
```

## 5. Personalization
Every prompt embeds the student's **real** data: AI Identity (goal, weak subjects, semester, dream company), classroom topic progress, coding stats (solved count, topic breakdown, streaks), roadmap progress + next milestone, resume analysis (score, missing skills). Rules in the system prompt force the model to reference these specifics. The study plan and recommendations are generated purely from this data.

## 6. Security
- Ownership checks on every conversation operation (`findByIdAndUserId`), no existence leaks.
- AI output is never trusted: category/action whitelists, max 3 actions, labels only, no arbitrary URLs.
- Frontend renders markdown-lite over HTML-escaped text (`textContent` for everything non-markdown); no raw `innerHTML` of model output.
- XSS on inputs: chat input is escaped end-to-end; message length capped server-side and client-side.
- Daily usage gate (429) prevents provider abuse; JWT-protected routes; SYSTEM prompts never exposed via API.
- ApiException/GlobalExceptionHandler map validation failures to clean 400s and provider failures to 503s.

## 7. Failure handling
- **Provider chain:** Groq -> OpenRouter -> Gemini; dead keys are skipped, timeouts fall through (configurable, 45s), all-down yields a clear 503 with nothing persisted and no usage recorded.
- **Daily limit:** 40 requests/day -> 429 with friendly message; rejected requests persist nothing.
- **Malformed AI output:** validator falls back to the raw text or a friendly fallback message; the chat still works.
- **Offline-safe UI:** recommendations, usage meter and study plan keep working with no provider.

## 8. AI integrations
- **Groq** (free, Llama 3.3 70B) - primary provider, key configured in `application.properties`.
- **OpenRouter** (free tier models) - plug-in by setting its key.
- **Gemini** - legacy integration retained as last resort.
- `scripts/mock-ai-server.mjs` allows running the whole chain offline for development/tests.

## 9. Testing
| Suite | Result |
|---|---|
| `e2e-ai-mentor.mjs` | **64 passed, 0 failed, 0 skipped** |
| `e2e-tests.mjs` (auth) | 37 passed |
| `e2e-dashboard.mjs` | 26 passed |
| `e2e-classroom.mjs` | 37 passed |
| `e2e-coding.mjs` | 57 passed |
| `e2e-roadmap.mjs` | 64 passed |
| `e2e-resume.mjs` | 70 passed |

The AI suite is adaptive: when providers are down it still runs the degradation checks and skips only live-chat assertions.

## 10. Remaining issues / future work
- Free-tier provider quotas (Groq ~5 requests/min, Gemini daily cap) - the failover chain mitigates this; a queue or caching layer would help under heavy use.
- API keys live in `application.properties` (fine for local dev); move to environment variables/secrets manager before any shared deployment.
- No per-provider usage split or token-budget alerts yet.
- Study plan is deterministic; an LLM-polished narrative version could be added while keeping the sum constraint.
