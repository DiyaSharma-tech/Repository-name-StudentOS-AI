# StudentOS-AI User Story Execution Flow

This tracker maps the requested story sequence to concrete build, fix, test, and validation gates in the current StudentOS-AI repository.

## Execution Sequence

```text
USER STORY 01
        |
BUILD + FIX
        |
USER STORY 02
        |
BUILD + TEST
        |
USER STORY 03
        |
BUILD + TEST
        |
...
        |
USER STORY 12
        |
AI + RESUME VALIDATION
        |
USER STORY 15
        |
CODING VALIDATION
        |
USER STORY 20
        |
MOCK INTERVIEW
        |
USER STORY 24
        |
APPLICATION FLOW
        |
USER STORY 27
        |
ADMIN
        |
USER STORY 29
        |
FULL E2E
        |
USER STORY 30
        |
DEPLOYMENT
```

## Story Gates

| Gate | Scope | Current repository mapping | Validation |
| :--- | :--- | :--- | :--- |
| User Story 01 | Authentication and account setup | `com.studentos.auth`, `login.html`, `register.html` | `AuthServiceTest`, `AuthControllerTest`, `JwtServiceTest` |
| Build + Fix | Stabilize login/register and identity flow | Email or phone login, BCrypt password hashing, JWT generation | `mvn test -Dspring.profiles.active=test` |
| User Story 02 | Student profile and dashboard foundation | `com.studentos.profile`, `dashboard.html`, `profile.html` | Covered by dashboard and E2E tests |
| Build + Test | Confirm profile-driven dashboard behavior | Dashboard aggregates student context and recommendations | `StudentOsE2EIntegrationTest` |
| User Story 03 | Learning, roadmap, and early student workflows | `roadmap.html`, `classroom.html`, `subject.html`, `topic.html` | Static route and backend integration checks |
| Build + Test | Confirm learning pages and navigation | Backend-served static frontend under `backend/src/main/resources/static` | Backend resource copy during Maven test |
| User Story 12 | AI and resume intelligence | `com.studentos.ai`, `com.studentos.resume`, `ai-assistant.html`, `resume.html`, `resume-analysis.html` | `AIAssistantServiceTest`, `AIAssistantControllerTest`, resume coverage in E2E |
| AI + Resume Validation | Validate grounded AI fallback and ATS flow | AI provider fallback, resume score history, job match support | `StudentOsE2EIntegrationTest`, AI unit tests |
| User Story 15 | Coding practice validation | `coding.html`, `problem.html`, coding progress dashboard widgets | Manual browser validation plus backend regression suite |
| Coding Validation | Verify problem page, submission history, and dashboard linkage | Static frontend assets and dashboard coding widgets | Open `coding.html` and `problem.html` after app startup |
| User Story 20 | Mock interview | `com.studentos.interview`, `interview.html`, `interview-session.html`, `interview-results.html` | Existing compiled interview tests and `backend/docs/INTERVIEW_REPORT.md` |
| Mock Interview | Validate interview lifecycle and scoring | Start interview, submit answers, finish, show analytics/history | Interview report documents 45 dedicated E2E checks |
| User Story 24 | Application flow | `com.studentos.opportunity`, `opportunities.html`, `opportunity-details.html`, `applications.html` | `OpportunityApplicationServiceTest`, `ApplicationControllerTest`, E2E |
| Application Flow | Validate discovery, apply, duplicate defense, notifications, activity | Application state machine with activity and notification side effects | `StudentOsE2EIntegrationTest` |
| User Story 27 | Admin | `com.studentos.admin`, `admin.html`, `admin-news.html`, `placement-admin.html` | `AdminControllerTest`, `AdminSecurityTest`, `AdminPlatformServiceTest` |
| Admin | Validate RBAC, analytics, broadcasts, audit logs | Admin-only endpoints and immutable audit events | `StudentOsE2EIntegrationTest` admin lifecycle |
| User Story 29 | Full E2E | Cross-module student lifecycle | `com.studentos.e2e.StudentOsE2EIntegrationTest` | Registration, profile, resume, recommendations, opportunities, activity, notifications, community, news, AI |
| Full E2E | Validate final integrated behavior | H2-backed offline integration flow | `mvn test -Dspring.profiles.active=test` |
| User Story 30 | Deployment | `run.ps1`, `status.ps1`, `stop.ps1`, `docker-compose.yml`, `backend/Dockerfile` | Local launch, health check, Docker readiness |
| Deployment | Validate production readiness | MySQL-backed dev profile and actuator health | `.\run.ps1`, then `.\status.ps1` |

## Required Validation Commands

Run the full automated backend regression suite:

```powershell
cd backend
mvn test "-Dspring.profiles.active=test"
```

Start the local integrated app:

```powershell
.\run.ps1
```

Check runtime status:

```powershell
.\status.ps1
```

Stop the local app:

```powershell
.\stop.ps1
```

## Current Baseline

- Backend automated tests: 149 passing, 0 failures.
- Full E2E test: `StudentOsE2EIntegrationTest` passes.
- AI validation: deterministic fallback path is covered when no provider key is configured.
- Admin validation: RBAC, broadcast, analytics, and audit log flows are covered.
- Application flow validation: opportunity apply, activity creation, and notification state are covered.
- Deployment validation still requires a live MySQL instance for `dev` or Docker Compose startup.

## Open Manual Checks

These are browser-facing checks and should be run after local startup:

| Page | Check |
| :--- | :--- |
| `/login.html` | Email and phone login both redirect to dashboard |
| `/dashboard.html` | Resume health, recommendations, activity, notifications, and coding/interview widgets render |
| `/resume.html` | Resume upload accepts supported files and shows analysis |
| `/coding.html` | Problem list loads and routes to `problem.html` |
| `/interview.html` | Interview setup, session, answer submission, and results pages connect cleanly |
| `/opportunities.html` | Search, detail view, apply action, saved opportunities, and application history work |
| `/admin.html` | Student users are denied; admin users see analytics and broadcast controls |

