# StudentOS-AI Career Copilot Architecture

## Purpose

Career Copilot gives each authenticated student one consolidated career-readiness view. It reuses existing StudentOS data instead of creating a separate career profile store:

- AI Identity / profile: target role, branch, semester, dream company, declared skills.
- Resume: latest resume, analyzed score, ATS score, extracted skills and projects.
- Classroom and roadmap progress: learning completion evidence.
- Coding arena: solved and attempted submissions, topic strength signals.
- Mock interviews: aggregate interview analytics and weakest category.
- Opportunities and applications: deterministic opportunity recommendations and tracked application statuses.
- Placement readiness: existing placement score when available.
- Study planner: optional sync action to regenerate today’s plan from current StudentOS context.

## Backend

The new backend surface is `com.studentos.career`.

- `CareerCopilotController` exposes authenticated endpoints under `/api/career`.
- `CareerCopilotService` builds deterministic intelligence from repositories and existing services.
- `CareerDtos` keeps the API payload explicit and UI-oriented.

Endpoints:

- `GET /api/career`: complete Career Copilot response.
- `GET /api/career/readiness`: readiness summary and evidence dimensions.
- `GET /api/career/skill-gaps`: target-role skill gap and skill evidence.
- `GET /api/career/recommendations`: next best career action.
- `POST /api/career/ask`: AI-backed answer when configured, deterministic fallback otherwise.
- `POST /api/career/sync-study-plan`: regenerates the current study plan and returns the latest next action.

Security:

- `/api/career/**` is authenticated in `SecurityConfig`.
- The API never accepts a user id from the client; it uses the authenticated principal.
- The AI prompt is constrained to supplied StudentOS context and explicitly forbids fabricated metrics, opportunities, requirements or achievements.

## Readiness Model

Readiness is intentionally evidence-based. The service can show per-dimension facts immediately, but it does not publish an overall score until at least two non-profile evidence sources exist. This avoids fake confidence for new students who have only profile text.

Dimensions may include:

- `LEARNING`: classroom progress, only when topics exist.
- `CODING`: solved problems and accepted-submission rate, only when attempts exist.
- `RESUME`: latest analyzed resume ATS score.
- `INTERVIEW`: average mock interview score.
- `PLACEMENT`: existing placement readiness score.
- `APPLICATIONS`: application progression conversion from tracked statuses.

Profile completeness is shown as context but is not counted as preparation evidence for the overall score.

## UI

The full page is `/career-copilot.html`, backed by:

- `/js/career-copilot.js`
- `/css/career-copilot.css`

It renders:

- target role and readiness state
- next best action
- readiness breakdown
- skill gap evidence
- resume, coding and interview intelligence
- matched opportunity cards
- application pipeline
- career ask box

The dashboard now includes a compact Career Copilot card that links into the full page.

## Validation

Focused tests live in `CareerCopilotServiceTest` and cover:

- no fabricated readiness score when evidence is insufficient
- backend target-role skill gap behavior
- readiness from real resume and coding signals
- interview-stage application priority
- deterministic ask fallback when AI is disabled

