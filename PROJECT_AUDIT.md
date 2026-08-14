# StudentOS-AI Project Audit

Audit date: 2026-08-14

## Architecture

The actual repository is not the Next.js/Prisma/Clerk/PostgreSQL stack described in the attached master prompt. The source of truth in this workspace is:

- Backend: Java 21, Spring Boot 3.5.4, Spring Security, Spring Data JPA, Hibernate.
- Database: MySQL 8 in dev/prod configuration, H2 in automated tests.
- Frontend: static HTML/CSS/JavaScript served from `backend/src/main/resources/static`.
- Authentication: custom email/phone login with BCrypt, JWT access tokens, refresh-token support, OTP flows, and role-based authorization.
- AI: Gemini provider plus OpenAI-compatible provider chain for mentor/assistant flows, with deterministic fallbacks when provider keys are unavailable.
- Deployment/runtime: Maven backend, `run.ps1`, `status.ps1`, `stop.ps1`, Dockerfile, and `docker-compose.yml`.

Root `package.json` is a legacy Node/Express starter and is not the canonical application runtime. There is no `apps/web`, Prisma schema, Clerk integration, or Next.js route tree in this repository.

## Existing Features

- Authentication and account security: register, login by email/phone, OTP verification, refresh, logout, session management, password reset/change, account deactivation.
- Student profile and dashboard: profile retrieval/update and aggregated dashboard API.
- Classroom and learning progress: subjects, topics, completion, progress, XP, achievements.
- Roadmap: personalized roadmap generation, progress, milestone detail, milestone completion.
- Resume: builder, upload, download, parsing, ATS analysis, job matching, version restore.
- AI mentor and AI assistant: conversations, usage limits, feedback, action confirmation, grounded student context, fallback responses.
- Coding practice: problem list/detail, run, submit, AI assist, submissions, progress, leaderboard, achievements.
- Mock interview: interview creation, current question, answer submission, finish/abandon, history, result, analytics, recommendations.
- Placement: drives, eligibility, applications, targets, recommendations, company matching, notifications, admin placement workflows.
- Opportunities: search/filter, recommendation, detail, matching, eligibility, save, apply, confirm, withdraw, history, AI analysis/explanation.
- Community: communities, posts, comments, answers, likes, saves, reports, people, alumni, mentorship, messages, moderation.
- News: list/search/filter, detail, recommended, trending, saved, read history, AI summary, admin news management.
- Activity and notifications: validated activity events, admin analytics, inbox, unread count, preferences, broadcast.
- Admin: users, roles, moderation, reports, announcements, opportunities, notifications, analytics, audit logs, settings, system health.

## Route Inventory

- Static pages found: 45 HTML files under `backend/src/main/resources/static`.
- Main user-facing pages include dashboard, classroom, subject/topic, profile, resume, coding/problem, roadmap, recommendations, AI mentor, AI assistant, opportunities, applications, community, news, interview, placement, leaderboard-style coding views, achievements, notifications, activity, security, and admin pages.
- Spring controllers found: 26 controller classes.
- JPA entities found: 89 entity classes.
- Automated test classes found: 49 Java test files.

## API Status

Primary API groups:

- `/api/auth`
- `/api/profile`
- `/api/dashboard`
- `/api/classroom`
- `/api/roadmap`
- `/api/coding`
- `/api/resume`
- `/api/ai`
- `/api/ai-assistant`
- `/api/interviews`
- `/api/placement`
- `/api/admin/placement`
- `/api/opportunities`
- `/api/applications`
- `/api/community`, `/api/communities`, `/api/posts`, `/api/questions`, `/api/answers`, `/api/reports`
- `/api/news`
- `/api/admin/news`
- `/api/recommendations`
- `/api/activity`
- `/api/notifications`
- `/api/admin`
- `/api/admin/notifications`

Most APIs resolve the authenticated principal server-side and use `findBy...AndUserId` or service-level ownership checks for user-owned records. Admin APIs are guarded by `@PreAuthorize` and route-level role checks.

## Database Status

- Dev/prod datasource points to MySQL.
- Test datasource uses H2 in MySQL compatibility mode with `ddl-auto=create-drop`.
- Schema is managed by a base schema plus SQL migrations under `backend/db/migrations`.
- Migrations exist through Part 23 notifications. Runtime entities now include additional domains such as classroom, coding, XP, achievements, roadmap, and placement.
- Dev profile uses `spring.jpa.hibernate.ddl-auto=update`, which is convenient locally but should be replaced with explicit migration management before production.

## Authentication Status

- Custom JWT security is implemented with `JwtAuthenticationFilter`, stateless Spring Security, BCrypt, refresh tokens, OTP flows, and role-aware `UserPrincipal`.
- Protected `/api/**` application areas require authentication, except auth bootstrap and public docs/health.
- Static HTML pages are publicly served; unauthorized API calls redirect/login through frontend handling rather than server-blocking page access.
- Admin APIs require admin/moderator/placement roles depending on route.

## AI Status

- Gemini configuration is server-side through `studentos.ai.gemini.*`.
- AI mentor supports provider failover through OpenAI-compatible providers and Gemini.
- Tests verify deterministic fallback behavior when provider keys are missing or provider calls fail.
- No browser-side AI key exposure was found in static JS.

## LocalStorage Usage

- `access_token` is stored in browser `localStorage` by `static/js/api.js`.
- Coding drafts are stored in `localStorage` as `studentos_draft_problem_{id}`.
- This is functional for the current app, but token-in-localStorage increases XSS blast radius. A hardened production path should prefer httpOnly secure cookies for access/refresh handling.

## Incomplete Or Risky Areas

- The attached prompt requests Next.js/Prisma/Clerk behavior that does not exist in this repository.
- Root `npm run build` is not available because the canonical app is Maven/Spring Boot, not Node.
- `application.properties` contains unsafe development defaults for `spring.datasource.password` and `jwt.secret`. Production must require environment-provided values.
- Static pages are not route-protected at the server level; API protection is the actual enforcement layer.
- Some pages may still be browser-only shells or lightly integrated views; full manual browser QA is required beyond the backend test suite.
- Dev database schema is partially managed by Hibernate `update`; migration drift is possible.
- Live external opportunity/news imports are disabled or demo-oriented in places and must not be represented as live current data without provider integration.

## Broken Features Found And Fixed In This Pass

- Resume frontend API calls in `resume.js`, `resume-analysis.js`, and `resume-builder.js` used `/resume...` paths instead of `/api/resume...`.
- Those calls would hit static routes instead of `ResumeController`.
- The paths were corrected to `/api/resume...`.

## Missing Features Relative To The Attached Prompt

These are missing because the repository uses a different architecture:

- Next.js app router under `apps/web`.
- React/TypeScript/Tailwind/lucide frontend.
- Prisma schema and Prisma client.
- PostgreSQL-specific configuration.
- Clerk authentication.
- Vercel-specific Next.js deployment configuration.

Equivalent product domains are implemented in Spring Boot/static frontend form.

## Critical Bugs / Security Risks

- Production-secret risk: default DB password and JWT secret are present in `application.properties`; these should be environment-only before deployment.
- Static page access: direct page loads are public; sensitive data remains API-protected, but page-level UX may display login-required errors rather than server redirects.
- Migration risk: `ddl-auto=update` in dev can hide schema drift.
- Frontend-only QA gap: backend tests pass, but no Playwright/browser E2E suite currently verifies every static page interaction.

## Existing Tests

- 49 Java test files.
- Full backend test suite passes with 149 tests.
- Coverage includes auth, admin, AI assistant, community, news, notifications, opportunities, recommendations, database integrity, and full cross-module E2E.

## Recommended Implementation Order

1. Finish User Story 01 stabilization: keep API/frontend path alignment clean, document real architecture, and verify Maven build/tests.
2. Harden User Story 02 authentication: remove unsafe defaults, tighten page-level login UX, verify admin route behavior manually.
3. Complete User Stories 03-05 around profile/onboarding/dashboard synchronization, using existing Spring APIs and static pages.
4. Validate learning/progress/roadmap/coding vertical slices with browser E2E checks.
5. Validate resume, AI mentor, AI assistant, and mock interview with provider-off and provider-on modes.
6. Validate opportunities/application/notification/activity data propagation.
7. Validate admin and moderation workflows.
8. Add or document a repeatable browser E2E suite before marking User Stories 29-30 complete.

## User Story 01 Status

Status: PASS for repository audit and backend automated baseline.

Evidence:

- Actual architecture inspected and documented.
- Static routes, controllers, database/entity status, auth, AI, localStorage, and configuration reviewed.
- Blocking resume frontend API mismatch fixed.
- Backend automated test suite passes.

## Validation Run

- `mvn test "-Dspring.profiles.active=test"` from `backend`: PASS, 149 tests, 0 failures, build success.
- `npm run build` from repository root: BLOCKED. The local npm installation fails before reading project scripts with `Cannot find module ... npm-cli.js`. The canonical application is not a Node build in this repository; root `package.json` also has no `build` script.
