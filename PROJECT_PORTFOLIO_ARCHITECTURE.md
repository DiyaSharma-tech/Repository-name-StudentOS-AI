# StudentOS-AI Project Portfolio Architecture

## Project Data Model

`PortfolioProject` stores student-owned project evidence in `portfolio_projects`.

Core fields:

- `userId`, `title`, `description`
- `problem`, `solution`, `outcome`
- `technologies`, normalized through the existing JSON-list converter
- `category`, `role`
- `githubUrl`, `liveUrl`
- `startDate`, `endDate`
- `status`: `PLANNED`, `IN_PROGRESS`, `COMPLETED`, `ARCHIVED`
- `featured`, `resumeSelected`
- cached public GitHub metadata: owner, repo, primary language, topics, stars, forks, repository dates, README availability, refresh timestamp
- last project analysis and timestamp

Every project is scoped by authenticated `userId`. The API never accepts `userId` from request bodies.

## Portfolio Architecture

`PortfolioController` exposes `/api/projects/**`.

`PortfolioService` owns:

- CRUD
- ownership checks
- validation
- completeness scoring
- GitHub import and refresh
- project analytics
- AI analysis fallback
- skill evidence for Career Copilot

Manual project management is the core feature and does not depend on GitHub or AI availability.

## GitHub Integration

There was no existing GitHub OAuth or token-encryption infrastructure. The implementation therefore uses public GitHub repository/profile APIs only:

- profile GitHub username is inferred from the existing AI Identity GitHub URL
- public repositories can be listed from that username
- public repository URLs can be imported manually
- imported project metadata is cached in `PortfolioProject`
- refresh is explicit, not performed on dashboard/page load

No GitHub token is stored.

## Repository Import

`POST /api/projects/github/import` accepts only `https://github.com/{owner}/{repo}`.

On import:

- GitHub repository metadata is fetched from `api.github.com`
- a project is created if no matching owner/repo exists for that user
- existing imports are refreshed instead of duplicated
- technology hints come from actual GitHub language/topic metadata
- status defaults to `IN_PROGRESS`, not `COMPLETED`

## Repository Refresh

`POST /api/projects/{id}/github/refresh` refreshes cached metadata only for the authenticated student's linked project.

Refresh failures return a controlled error and do not delete existing project data.

## GitHub Token Security

No OAuth token or GitHub secret is requested or stored. If OAuth is added later, tokens must remain server-side and encrypted using a dedicated secret-management path.

## Project AI Analysis

`POST /api/projects/{id}/analyze` generates a project analysis from stored project data, public GitHub metadata and profile target role.

If an AI provider is enabled, the prompt explicitly forbids invented features, metrics, technologies, commits, users, scale or business impact. If AI fails or is disabled, deterministic analysis is stored instead.

## Skill Evidence

Project technologies contribute `PROJECT` skill evidence to Career Copilot. This is evidence only; it does not claim proficiency or expertise.

Skill confidence increases only when multiple independent sources agree, such as profile, resume, classroom and project evidence.

## Career Integration

Career Copilot now includes a `projects` section with:

- total projects
- completed projects
- featured projects
- portfolio completeness
- demonstrated project technologies
- target-role project recommendation

Career skill gaps include `PROJECT` as one possible evidence source.

## Resume Integration

Projects support `resumeSelected` to mark resume-ready candidates. The system recommends resume inclusion but does not automatically alter a resume without a student action.

## Roadmap And Study Planner

Portfolio gaps are exposed as career recommendations. The Study Planner can be regenerated through Career Copilot after portfolio changes, using the existing planner flow.

## Analytics

Portfolio summary tracks:

- total projects
- completed and in-progress projects
- featured projects
- GitHub-connected projects
- live demo projects
- portfolio completeness
- category distribution
- technology distribution

Dashboard consumes this summary.

## Notifications, Achievements And XP

Notifications are emitted only for meaningful events:

- project created
- GitHub project imported
- project completed
- project featured

XP is awarded once for project completion through the existing XP idempotency model.

Achievement hooks can be extended with persisted achievement definitions. No XP is awarded for opening portfolio pages, viewing projects or refreshing GitHub data.

## API Endpoints

- `GET /api/projects`
- `POST /api/projects`
- `GET /api/projects/{id}`
- `PATCH /api/projects/{id}`
- `DELETE /api/projects/{id}`
- `POST /api/projects/{id}/featured?value=true|false`
- `POST /api/projects/{id}/archive`
- `POST /api/projects/{id}/analyze`
- `GET /api/projects/github/status`
- `GET /api/projects/github/repositories`
- `POST /api/projects/github/import`
- `POST /api/projects/{id}/github/refresh`
- `POST /api/projects/ideas`

## Security And SSRF Protection

Validation rules:

- live demo URLs must be `https://`
- GitHub URLs must be `https://github.com/{owner}/{repo}`
- GitHub API calls are hardcoded to `https://api.github.com`
- owner/repo path segments are validated
- arbitrary server-side URL fetch is not exposed
- all project ID operations use `findByUserIdAndId`
- cross-user IDs return not found

## Testing

Portfolio tests cover:

- manual project creation
- technology normalization
- malicious URL rejection
- cross-user not-found behavior
- duplicate GitHub import prevention
- GitHub URL SSRF guard
- project skill evidence

