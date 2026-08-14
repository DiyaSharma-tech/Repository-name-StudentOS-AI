# StudentOS-AI Project Workspace Architecture

## Project Lifecycle

The workspace extends the existing US36 portfolio project record instead of creating a duplicate project system.

Lifecycle states:

- `IDEA`
- `PLANNING`
- `DEVELOPMENT`
- `TESTING`
- `DEPLOYMENT`
- `COMPLETED`
- `ARCHIVED`

Portfolio status remains available for portfolio-facing views: `PLANNED`, `IN_PROGRESS`, `COMPLETED`, `ARCHIVED`.

## Project Data Model

`PortfolioProject` now also stores workspace fields:

- lifecycle
- workspace category: `ACADEMIC`, `HACKATHON`, `PERSONAL`, `OPEN_SOURCE`, `STARTUP`, `PORTFOLIO`, `RESEARCH`, `OTHER`
- target users
- target role
- target completion date
- hackathon mode
- MVP must-have / should-have / nice-to-have lists
- demo-data flag

The existing portfolio fields continue to support title, description, problem, solution, outcome, technologies, GitHub, live demo, dates, featured and resume-selected state.

## Task System

`ProjectTask` stores project implementation tasks:

- title, description
- status: `TODO`, `IN_PROGRESS`, `BLOCKED`, `COMPLETED`
- priority: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`
- estimated minutes
- assignee text
- milestone reference
- simple dependency reference
- completion timestamp

Progress is `completed tasks / total tasks`.

## Milestone System

`ProjectMilestone` stores delivery milestones:

- title, description
- status: `NOT_STARTED`, `IN_PROGRESS`, `COMPLETED`, `BLOCKED`
- target date
- completion timestamp

Milestone completion awards XP once and emits a meaningful notification.

## Requirement And Feature Systems

`ProjectRequirement` tracks scoped requirements with title, description, priority and status.

`ProjectFeature` tracks product features with name, description, priority, status and estimated effort.

These are deliberately lightweight. They support planning without creating a separate project-management product.

## Team System

`ProjectTeamMember` supports simple collaboration:

- member user id
- role: `OWNER`, `ADMIN`, `DEVELOPER`, `DESIGNER`, `AI_ENGINEER`, `TESTER`, `DOCUMENTATION`

Owner-managed additions are supported. The implementation verifies owner or team membership before project access. It does not implement full invitation accept/reject workflow in this iteration.

## GitHub Integration

The workspace reuses US36 public GitHub import/refresh:

- project GitHub URL
- owner/repo
- primary language
- topics
- stars/forks
- README availability
- explicit refresh only

No GitHub tokens are stored.

## AI Planner

`POST /api/projects/{id}/ai-plan` supports modes:

- `PLAN`
- `TASKS`
- `ARCHITECTURE`
- `DATABASE`
- `API`
- `TESTING`
- `DEPLOYMENT`
- `DOCUMENTATION`

AI receives only project/profile planning context. It must not claim features, APIs, databases, deployments, tests, GitHub repositories or metrics exist unless those facts are supplied.

If AI is disabled or fails, deterministic planning guidance and task suggestions are returned.

## Documentation

`ProjectDocumentation` stores editable sections:

- overview
- features
- architecture
- installation
- API
- database
- testing
- deployment
- future scope

Content has `updatedAt`; no complex version-control system is implemented.

## Testing Workspace

`ProjectTestItem` tracks explicit test checklist items:

- category: unit, integration, API, security, E2E, performance, UI
- status: todo, pass, fail, blocked
- notes

The system reports counts from stored records only. It does not claim a test passed unless the student records it as `PASS`.

## Deployment

`ProjectDeployment` stores:

- environment: development, staging, production
- platform
- deployment URL
- status: not deployed, deploying, deployed, failed
- last deployment timestamp
- notes

Deployment URLs must use `https://`.

## Project Health

Health is deterministic:

- `COMPLETED` when lifecycle/status is completed
- `BLOCKED` when any task is blocked or any test failed
- `AT_RISK` when overdue, or due soon with less than 70% task progress
- `HEALTHY` otherwise

Missing deadlines are reported as `NO_DEADLINE`, not overdue.

## Hackathon Mode

Hackathon mode uses the same workspace records plus:

- MVP must-have / should-have / nice-to-have lists
- demo readiness checklist
- demo readiness score out of 10

The checklist uses actual fields and records only: problem, solution, MVP scope, stack, completed tasks, GitHub, tests, live demo, deployment stage and portfolio/resume readiness.

## Portfolio Conversion

`POST /api/projects/{id}/convert-to-portfolio` requires the project to be completed. It marks the same project record as completed, featured and resume-selected. This avoids duplicate project records.

## Resume Integration

`POST /api/projects/{id}/add-to-resume` marks the project as `resumeSelected`. It does not modify resume content automatically.

## Skill And Career Integration

Technologies on workspace projects are the same technologies consumed by Portfolio and Career Copilot as `PROJECT` skill evidence. Project evidence does not imply expertise.

Career Copilot already consumes portfolio totals, completion, featured projects, technologies and role-gap recommendations.

## Study Planner And Roadmap Integration

Workspace tasks can be used as actionable study/project work. This iteration exposes the task data and project links; it does not automatically create duplicate daily study tasks or auto-complete roadmap milestones without objective matching.

## Analytics

Workspace analytics are exposed through workspace overview:

- task totals and completion
- blocked tasks
- test pass/fail/blocked/pending counts
- progress
- health
- deadline status
- demo readiness

Dashboard continues to show portfolio-level project totals.

## Events, Notifications And XP

Events are recorded through the existing event system for:

- project task completed
- project milestone completed
- project added to portfolio
- team member added

Notifications are limited to meaningful changes. XP is idempotently awarded for project completion, task completion and milestone completion.

## API Endpoints

Project workspace endpoints extend `/api/projects`:

- `GET /api/projects/{id}/workspace`
- `GET|POST /api/projects/{id}/tasks`
- `PATCH|DELETE /api/projects/{id}/tasks/{taskId}`
- `GET|POST /api/projects/{id}/milestones`
- `PATCH /api/projects/{id}/milestones/{milestoneId}`
- `GET|POST /api/projects/{id}/requirements`
- `PATCH /api/projects/{id}/requirements/{requirementId}`
- `GET|POST /api/projects/{id}/features`
- `PATCH /api/projects/{id}/features/{featureId}`
- `GET|POST /api/projects/{id}/documentation`
- `GET|POST /api/projects/{id}/tests`
- `PATCH /api/projects/{id}/tests/{testId}`
- `GET|POST /api/projects/{id}/deployments`
- `PATCH /api/projects/{id}/deployments/{deploymentId}`
- `GET|POST /api/projects/{id}/team`
- `POST /api/projects/{id}/ai-plan`
- `POST /api/projects/{id}/convert-to-portfolio`
- `POST /api/projects/{id}/add-to-resume`

## Security

Security rules:

- all endpoints require authentication
- project owner or team membership is verified before access
- owner-only team management
- client-supplied owner/user id is ignored
- child records are always loaded through project id
- deployment URLs require `https://`
- GitHub URL and SSRF protections remain from US36
- AI context excludes credentials, tokens and secrets

## Testing

Added service tests cover:

- workspace progress and health
- deadline status
- task completion XP/event behavior
- cross-user access rejection
- unsafe deployment URL rejection
- AI planner deterministic fallback

