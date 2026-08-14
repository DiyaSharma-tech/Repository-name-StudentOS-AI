# Study Planner Architecture

User Story 34 adds a persisted, deterministic-first study planner under `com.studentos.studyplan`. It reuses existing StudentOS modules and does not create another classroom, roadmap, coding, resume, or placement system.

## Architecture

```mermaid
flowchart TD
  A["Student profile and AI Identity"] --> E["StudyPlannerService"]
  B["Classroom, coding, roadmap, resume, interview, placement, opportunities"] --> E
  C["Personalization and analytics signals"] --> E
  D["Study preferences"] --> E
  E --> F["StudyPlan"]
  E --> G["StudyTask"]
  E --> H["WeeklyGoal"]
  G --> I["Activity events, notifications, XP, achievements"]
  F --> J["Dashboard Today's Plan"]
```

## Database Models

- `StudyPlan`: one daily plan per user/date, with `availableMinutes`, `plannedMinutes`, `weekStart`, status, strategy, timestamps.
- `StudyTask`: persisted task with user ownership, plan id, type, priority, source, reason, reference type/id, target date, status, start/complete/skip timestamps, and reschedule source.
- `StudyPreference`: optional user preference with daily minutes, preferred focus, and difficulty.
- `WeeklyGoal`: small set of weekly goals with type, target/current, status, start/end dates.

Every planner table stores `userId`; API reads and writes always use the authenticated principal.

## APIs

- `GET /api/study-plan/today`
- `GET /api/study-plan/week`
- `POST /api/study-plan/generate`
- `GET /api/study-plan/preferences`
- `PUT /api/study-plan/preferences`
- `POST /api/study-plan/tasks/{taskId}/start`
- `POST /api/study-plan/tasks/{taskId}/complete`
- `POST /api/study-plan/tasks/{taskId}/skip`
- `GET /api/study-plan/review`

These endpoints are protected in `SecurityConfig` under `/api/study-plan/**`.

## Task Sources

Tasks can come from:

- `CLASSROOM`: next incomplete active topic.
- `CODING`: real active coding problem not already solved.
- `ROADMAP`: next active roadmap milestone.
- `RESUME`: missing or low ATS resume state.
- `INTERVIEW`: missing or low latest mock interview score.
- `PLACEMENT`: low readiness dimensions.
- `OPPORTUNITY`: real active opportunity with deadline within three days.
- `PERSONALIZATION`: incomplete AI Identity/profile.

## Priority Algorithm

The planner ranks candidates deterministically:

1. Priority: `CRITICAL`, `HIGH`, `MEDIUM`, `LOW`.
2. Preferred focus match: learning, coding, career, placement, or balanced.
3. Stable title order.

Examples:

- Low resume ATS creates a high-priority resume task.
- Fewer than five solved coding problems creates a high-priority coding task.
- Upcoming opportunity deadline within three days creates a high-priority opportunity task.
- Missing profile fields creates a high-priority AI Identity task.

## Time Allocation

Daily minutes default to 120. Valid preference values are constrained to 30-300 minutes. Each candidate is clamped to 10-90 minutes, and tasks are only persisted while total planned minutes stays within the available daily budget.

## Daily Plan Generation

`StudyPlannerService.generateForDate` loads authenticated student state, preferences, active roadmap, classroom progress, coding progress, resume, latest interview score, placement readiness, and opportunities. It persists the plan and selected tasks, then returns a `PlanView`.

If a plan already exists, `GET /today` returns it instead of generating random alternatives. `POST /generate` rebuilds not-started tasks while preserving completed/skipped history.

## Weekly Plan Generation

`GET /week` generates or returns seven daily plans for the current Monday-Sunday week. Candidate rotation prevents seven identical schedules while still using the same deterministic student state. Weekly goals are capped to three.

## Task Actions

- Start: sets `IN_PROGRESS` and `startedAt`.
- Complete: sets `COMPLETED`, awards idempotent planner XP, evaluates achievements, emits event and notification, updates weekly goals.
- Skip: sets `SKIPPED`, records event, and creates a future rescheduled copy without XP penalty.
- View: uses `actionUrl` to route to the owning module.

Double completion is safe because completed tasks return immediately and XP uses `(user, source, taskId)` idempotency.

## Events And Notifications

Planner events added:

- `STUDY_PLAN_GENERATED`
- `STUDY_TASK_STARTED`
- `STUDY_TASK_COMPLETED`
- `STUDY_TASK_SKIPPED`
- `STUDY_TASK_RESCHEDULED`
- `WEEKLY_GOAL_COMPLETED`

Notifications are created for meaningful events: daily plan ready, task completed, and task rescheduled. Skips are recorded as events but do not notify.

## Analytics And Personalization

`GET /api/study-plan/review` calculates planned tasks, completed tasks, skipped tasks, completion rate, planned minutes, completed minutes, biggest improvement, biggest weakness, and next-week priority from actual `StudyTask` rows.

Personalization adapts deterministically because completed/skipped planner tasks are durable event and task data. Existing dashboard/personalization services can consume these rows in later stories without recalculating from browser state.

## AI Integration

The existing `/api/ai/study-plan` endpoint remains an AI-adjacent study-plan assistant. The persisted planner does not let AI decide ownership, task status, time limits, progress, XP, or database writes. If AI explanation/refinement is added later, it must only refine `strategy` or task explanations after deterministic tasks and minutes have already been selected.

Fallback behavior is built in: the persisted planner does not depend on Gemini and works when AI is unavailable.

## Security

- No planner API accepts `userId` from request bodies or query strings.
- Task mutations use `findByIdAndUserId`.
- Invalid task ids and invalid daily minutes are rejected.
- Cross-user access returns not found through the normal resource path.
- Completion and skip actions are transactional.

## Testing

`StudyPlanServiceTest` validates:

- Limited time plans stay within budget.
- New students receive onboarding and classroom tasks.
- Skipped tasks are rescheduled without XP penalty.
- Double completion awards XP once.
- Cross-user task access is rejected.
- Invalid preference minutes are rejected.
