# Mock Interview Module - Technical Report (Part 9)

## 1. Files created / modified

### Backend (Spring Boot, Java 21, Maven) - `backend/src/main/java/com/studentos/interview/`
| File | Purpose |
|---|---|
| `context/InterviewContext.java` | Immutable, personal context for question generation and evaluation: role/company/difficulty, real profile skills + weak subjects, resume projects (from DB only), coding stats, roadmap status, and the student's own previous interview performance summary. The AI can never invent student data - project questions can only reference projects that exist on the resume. |
| `provider/InterviewAIService.java` | The interview AI layer: builds the generation/evaluation prompts (prompt-injection defense: student answer is always UNTRUSTED DATA), calls the shared `AIProvider` failover chain with a hard timeout (default 30s) and at most one retry, then parses/validates the structured JSON. Every score is clamped to 0-100, questions/lists are length-checked, invalid entries are dropped. 503 on failure - never a fabricated response. |
| `entity/MockInterview.java` | Interview session (user, type TECHNICAL/HR/BEHAVIORAL/CODING/MIXED, difficulty, role, company, question count, status CREATED→IN_PROGRESS→COMPLETED/ABANDONED, overall score, readiness label). |
| `entity/InterviewQuestion.java` | Generated questions (number, text, type, difficulty, topic, expected concepts stored server-side only, `problem_id` FK to the Part 6 arena when the question IS a real coding problem). |
| `entity/InterviewAnswer.java` | User answers (text, source TEXT/VOICE/CODE), unique per question. |
| `entity/InterviewFeedback.java` | Per-answer AI evaluation (6 dimension scores, overall, strengths/weaknesses/suggestions, free-text feedback). |
| `entity/InterviewScore.java` | Final per-interview score row (4 dimension scores, overall, readiness, type, topic, roadmap id, completed_at) - the source of truth for all analytics. |
| `repository/*` | 5 Spring Data repositories, all owner-scoped (`findByIdAndUserId`, `findByQuestionId`, etc.). |
| `dto/*` | `CreateInterviewRequest` (Jakarta-validated: type enum, role ≤200, difficulty, 5-20 questions), `CurrentQuestionDTO` (never contains expected concepts or rubrics), `SubmitAnswerRequest` (≤20000 chars), `AnswerSubmissionResultDTO`, `AnswerFeedbackDTO`, `InterviewDTO`, `InterviewResultDTO` (+ per-question review), `InterviewAnalyticsDTO`, `InterviewRecommendationDTO` (fixed enum actions only). |
| `service/InterviewContextService.java` | Assembles the context from `StudentContextService` (Part 8) + resume repositories; bounded reads (max 8 entries per list) so prompts cannot bloat. |
| `service/InterviewQuestionService.java` | Creates the question set: CODING interviews reuse real active Part 6 problems (referenced by `problem_id`, difficulty-matched with progression, never AI-fabricated); all other types are AI-generated, validated, and persisted once at creation - the live session never regenerates. |
| `service/InterviewEvaluationService.java` | Runs one answer through the AI, stores validated feedback. |
| `service/InterviewScoringService.java` | Deterministic final scoring: overall = average of per-answer evaluations (the AI never picks the final score); MIXED interviews aggregate the four dimensions with configurable weights (40/20/20/20). Readiness = score ±3 by trend vs the previous attempt, clamped 0-100, labeled STRONG/GOOD/NEEDS_IMPROVEMENT/NEEDS_SIGNIFICANT_PREPARATION at configurable thresholds (85/70/50). |
| `service/InterviewAnalyticsService.java` | Aggregates scores into the dashboard/AI-Mentor analytics (counts, averages, band counts, by-type, by-topic, trend, weakest topic, rule-based summary note). Pure DB aggregation - no AI call. |
| `service/InterviewRecommendationService.java` | Deterministic recommendations (actions are a fixed enum: PRACTICE_DSA, OPEN_ROADMAP, OPEN_CODING, ASK_AI_MENTOR, START_INTERVIEW). Safe offline. |
| `service/InterviewRateLimitService.java` | Per-user in-memory sliding-window limiter (default 25 AI calls/hour) applied to both interview creation and answer evaluation. Documented as a production limitation (single-instance). |
| `service/RoadmapInterviewSync.java` | Part 4 integration: on completion, INTERVIEW/CODING_TEST milestones are marked COMPLETED (score ≥70) or unlocked AVAILABLE for retry; bounded to those categories only. |
| `service/InterviewService.java` | Orchestration: start (rate-limited, context built, questions generated), submitAnswer (answer saved FIRST, then evaluation; on provider failure the answer is kept and the user may retry), finish (deterministic scoring, roadmap sync, score history), history/result/abort with strict ownership. |
| `controller/InterviewController.java` | REST endpoints (see section 3), JWT-authenticated via `@AuthenticationPrincipal`. |

### Cross-module integrations
| File | Change |
|---|---|
| `ai/context/StudentAIContext.java` | New `InterviewInfo` record (count, average/latest/highest, performance summary). |
| `ai/context/StudentContextService.java` | Builds `InterviewInfo` from `InterviewAnalyticsService` for every AI Mentor request. |
| `ai/prompt/AIMentorPromptBuilder.java` | Renders the interview block into the mentor's system prompt (mock interview attempts, scores, summary). |
| `ai/prompt/AIResponseValidator.java` + `AIMentorPromptBuilder` | `START_INTERVIEW` added to the action whitelist. |
| `security/SecurityConfig.java` | `/api/interviews/**` registered as authenticated. |
| `common/GlobalExceptionHandler.java` | Handlers for `RateLimitException` (429 + `Retry-After`), `IllegalArgumentException` (400), `IllegalStateException` (409). |
| `resources/application.properties` | `studentos.interview.*` block: ai-timeout-seconds=30, rate-limit.max=25, weights, readiness thresholds. |
| `db/schema.sql` + `db/migrations/2026_part9_interview_scores.sql` | Idempotent migration adding `user_id`, `interview_type`, `topic`, `roadmap_id`, `completed_at` + index to `interview_scores` (MySQL 8.0-safe via information_schema check). |

### Frontend (served from `backend/src/main/resources/static/`)
| File | Purpose |
|---|---|
| `interview.html` | Setup page: type/role/company/difficulty/count form, analytics card, past-interviews history list. |
| `interview-session.html` | Live session: progress track, question card (type/difficulty/topic tags), answer textarea (20000 limit), per-answer AI feedback panel with dimension scores + strengths/weaknesses/suggestions, next/finish/abandon controls. |
| `interview-results.html` | Result page: overall ring, dimension bars, aggregate strengths/weaknesses, expandable per-question review with saved feedback. |
| `css/interview.css` | Full responsive styling consistent with the existing arena theme. |
| `js/interview.js`, `js/interview-session.js`, `js/interview-results.js` | Page logic; all dynamic content HTML-escaped before rendering. |
| `dashboard.html` + `js/dashboard.js` | New "Interview Practice" widget: average/latest/highest/readiness bars + summary note; "Start Interview" nav link. |
| All app pages | "Mock Interviews" nav entry added. |
| `js/ai-mentor.js` | `START_INTERVIEW` action mapped to `/interview.html`. |

### Tests
| File | Purpose |
|---|---|
| `scripts/e2e-interview.mjs` | **45 checks**: auth, validation (type/role/count), empty analytics, recommendations, full lifecycle (start → 5 questions → answers with per-question feedback → finish → deterministic scoring → roadmap sync), analytics/history/result, cross-user isolation (404), coding interview using REAL DB problems (`problem_id` verified), per-user rate limit (429 + nothing persisted), AI-down degradation (503 + nothing persisted + analytics still work), no expected-concepts leak to the client. Uses the mock provider server (below) on a second instance, so it is fully offline-safe. |
| `scripts/mock-ai-server.mjs` | Extended to answer interview prompts: `MOCK-INTERVIEW-GENERATOR` returns a valid `{questions:[...]}` JSON array, `MOCK-INTERVIEW-EVALUATOR` returns a valid evaluation JSON (overall 79) - deterministic, so scoring assertions are exact. |

## 2. Database
Tables (already created in Part 9's schema work, migration applied): `mock_interviews`, `interview_questions`, `interview_answers`, `interview_feedback`, `interview_scores`.
- `interview_answers.question_id` UNIQUE → one answer per question.
- `interview_feedback.answer_id` UNIQUE → one evaluation per answer.
- `interview_scores.interview_id` UNIQUE → one final score per interview.
- All cascade from `mock_interviews`; `interview_questions.problem_id` → `coding_problems` (SET NULL) keeps real coding problems in sync with Part 6.

## 3. REST API (all under `/api/interviews`, JWT-authenticated)
| Endpoint | Purpose |
|---|---|
| `POST /api/interviews` | Start an interview (`{interviewType, role, company?, difficulty, numberOfQuestions}`). Rate-limited (429). Returns the session DTO. |
| `GET /api/interviews/{id}/current-question?questionNumber=n` | The question only - expected concepts/rubrics never leave the server. 404 for other users' interviews. |
| `POST /api/interviews/{id}/questions/{n}/answers` | Submit an answer (`{answerText ≤20000, answerSource}`). Answer is saved first; AI evaluation is rate-limited. Returns feedback + next question (or `nextQuestionAvailable:false`). Duplicate answer → 409. Provider down → 503 with "answer saved" message. |
| `PUT /api/interviews/{id}/finish` | Compute final score + readiness, persist score row, sync roadmap milestones. |
| `PUT /api/interviews/{id}/abandon` | Mark ABANDONED. |
| `GET /api/interviews/history` | Interview list for the user. |
| `GET /api/interviews/{id}/result` | Full result incl. per-question reviews and aggregate strengths/weaknesses. |
| `GET /api/interviews/analytics` | Dashboard/AI-Mentor analytics (pure aggregation, no AI call). |
| `GET /api/interviews/recommendations` | Deterministic recommendations with safe enum actions. |

## 4. Verification
- `mvn -DskipTests package` - clean build.
- `node scripts/e2e-interview.mjs` - **45/45 PASS** (lifecycle, scoring determinism, coding-problem reuse, rate limiting, AI-down degradation, cross-user isolation).
- Regression: `node scripts/e2e-dashboard.mjs` (26/26 PASS), `node scripts/e2e-ai-mentor.mjs` (64/64 PASS) - the AI Mentor context/action changes did not break Part 8.
- Migration applied to the live MySQL 8.0 database; server boots on 8081; all new pages serve 200.

## 5. Known limitations (documented, not fixed)
- Rate limiter is in-memory per instance (fine for single-node deployment; needs Redis for multi-instance).
- The expected-concepts list for AI-generated questions is a server-side hint only; coding interviews use the real problem's test cases instead of AI scoring.
- 20-question marathons may take ~20-40s of total AI time (one call per answer); each call is individually time-boxed at 30s with one retry.
