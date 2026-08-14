# Job Application Architecture

## Opportunity Architecture
StudentOS-AI implements job search and application tracking in the existing Spring Boot opportunity module. Catalog data lives in `opportunities`, requirements in `opportunity_requirements`, saved records in `saved_opportunities`, student application records in `opportunity_applications`, and lifecycle events in `opportunity_application_history`.

## Opportunity Sources
Each opportunity carries a source: `INTERNAL`, `ADMIN`, `EXTERNAL_API`, `IMPORTED`, `DEMO`, or `PARTNER`. The UI displays the source and does not claim live external data unless the row was imported from a configured provider.

## Discovery, Search, Filtering, Sorting
`GET /api/opportunities` supports search, keyword, type, role, location, remote, company, experience, skills, salary range, deadline range, eligible-only, saved-only, sorting, and pagination. Personalized filters are computed server-side from authenticated user data.

## Matching Algorithm
The match score is deterministic. It combines eligibility, required/preferred skill coverage, resume alignment when an analyzed resume exists, career alignment, and experience fit. The response includes `formula`, `matchLevel`, and explanation fields, so scores are reproducible and not AI-generated.

## Skill Matching
Required and preferred opportunity skills are compared with profile and resume skills. Responses include matched required skills, missing required skills, matched preferred skills, resume missing keywords, and relevant resume projects.

## Eligibility
Eligibility reuses the placement eligibility service with opportunity-specific requirements. It avoids sensitive inference and returns verified/unverified checks based on actual profile data.

## Application Lifecycle and Events
Students can create applications, confirm external completion, withdraw, update notes, and record lifecycle events. Supported statuses are `INTERESTED`, `APPLIED`, `ASSESSMENT`, `SHORTLISTED`, `INTERVIEW`, `OFFERED`, `SELECTED`, `REJECTED`, and `WITHDRAWN`. Same-status events are idempotent except optional note/history recording.

## Deadline and External Application Handling
Expired active opportunities surface as `EXPIRED` through effective status checks. External application URLs are validated before display. Opening an external URL records only an interested application until the student explicitly confirms completion.

## AI Application Advisor
Application preparation uses deterministic match data to return `Apply`, `Consider Applying`, `Needs Review`, or `Insufficient Data`. AI opportunity analysis is available through the existing analysis endpoint and falls back to deterministic guidance when no AI provider is enabled.

## Resume, Cover Letter, and Portfolio Integration
Applications can attach a resume and store a student-edited cover note. Preparation output highlights resume gaps, missing skills, and project evidence from existing resume/profile records. StudentOS does not invent achievements, metrics, employment, or company relationships.

## Interview, Study Planner, Career Copilot, and Placement
Application preparation links to resume, coding, interview command center, and Career Copilot surfaces. Application statuses expose interview preparation when the application reaches shortlisted/interview states. Placement analytics remain based on placement and application records, not inferred external outcomes.

## Analytics, Notifications, Achievements, XP
Application analytics are computed from actual application status counts and match scores. Notifications are emitted for real application creation/status transitions. Existing achievement and XP systems should unlock only from actual completion/milestone data, not opportunity views.

## Database
Part 26 widens opportunity type/source enums and application statuses. `backend/db/schema.sql` includes the current opportunity tables for fresh database builds.

## APIs
Primary APIs include:

- `GET /api/opportunities`
- `GET /api/opportunities/{id}`
- `GET /api/opportunities/recommended`
- `POST /api/opportunities/{id}/match`
- `POST /api/opportunities/{id}/save`
- `DELETE /api/opportunities/{id}/save`
- `POST /api/opportunities/{id}/apply`
- `GET /api/applications`
- `POST /api/applications`
- `GET /api/applications/{id}`
- `PATCH /api/applications/{id}`
- `POST /api/applications/{id}/event`
- `POST /api/applications/{id}/prepare`

## Authorization and Security
Student APIs derive ownership from the JWT principal. Application detail, history, notes, events, and preparation verify that the authenticated user owns the application. AI prompts treat opportunity descriptions as untrusted content and never expose API keys, tokens, credentials, or system prompts.

## External API Integration
External import uses provider records only when configured and enabled. There is no invented jobs API. Deduplication uses source and source opportunity id, with URL validation before persistence/display.

## Testing
Validation run for this implementation:

- `node --check backend/src/main/resources/static/js/opportunities.js`
- `node --check backend/src/main/resources/static/js/opportunity-details.js`
- `node --check backend/src/main/resources/static/js/applications.js`
- `mvn test` in `backend`: 180 tests passed, 0 failed

Browser E2E, mobile screenshots, and accessibility audits were not run in this pass.
