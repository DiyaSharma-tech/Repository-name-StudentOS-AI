# Academic Command Center Architecture

## 1. Academic Architecture
User Story 41 adds an `academic` Spring Boot module and `/academic.html` UI. It does not replace Dashboard, Classroom, Study Planner, AI Mentor, Career Copilot, Roadmap, Notifications, Achievements, XP, or authentication.

## 2. Semester
`AcademicSemester` is owned by `userId` and stores name, academic year, dates, status, optional attendance threshold, and optional grade method.

## 3. Subjects
`AcademicSubject` belongs to a semester and stores code, name, credits, optional faculty, status, optional grade/grade point, and optional `classroomSubjectId` link.

## 4. Topics
`AcademicTopic` stores unit/module/topic/subtopic structure using `parentTopicId`, with status `NOT_STARTED`, `LEARNING`, `PRACTICING`, or `MASTERED`. Mastery is never set automatically by AI.

## 5. Attendance
Attendance stores held, attended, missed, upcoming classes, and optional subject threshold override.

Formula: `(attended / held) x 100`. If held is `0`, percentage is `null` and status is `UNKNOWN`.

## 6. Assessments
Assessments support quiz, assignment, midterm, lab, project, internal, end semester, and other.

## 7. Marks
Validation rejects negative marks, non-positive max marks, and obtained marks above max marks.

## 8. Grades
Grades are stored only when supplied. No universal grading scheme is assumed.

## 9. GPA
GPA is calculated only for subjects with credits and grade points.

Formula: `sum(credit x grade point) / sum credits`.

## 10. CGPA
CGPA is not fabricated. The API exposes `null` unless an institutional method and historical data are implemented.

## 11. Assignments
Assignments support title, subject, deadline, priority, status, submission status, and estimated time. Incomplete past-deadline assignments are displayed as overdue. Completed assignments are never marked overdue.

## 12. Exams
Exams support type, date, time, location, syllabus, status, and countdown labels.

## 13. Syllabus
Syllabus completion uses `MASTERED topics / total topics`.

## 14. Academic Analytics
Analytics include overall performance, subject performance, weak subjects, weak topics, GPA where supported, workload, and career connections.

## 15. Academic Risk
Risks are deterministic: low attendance, low marks, missed assignments, approaching exam, syllabus behind, and high workload.

## 16. AI Academic Copilot
`POST /api/academic/ai/analyze` supplies only academic context and never secrets. If AI fails, deterministic fallback still answers from records.

## 17. AI Study Planning
Recommendations include subject, topic, duration, priority, and reason. `POST /api/academic/ai/study-plan/accept` creates a Study Planner task only after confirmation.

## 18. Attendance Projection
Projection uses `(attended + future attended) / (held + upcoming) x 100` and states approximate outcomes, never guarantees.

## 19. Learning Integration
Academic subjects may link to existing Classroom subjects by `classroomSubjectId`.

## 20. Coding Integration
Programming subjects can use academic topics and Career/Coding evidence, but coding score is not converted into academic marks.

## 21. Study Planner
Accepted academic recommendations create `StudyTask` records with `referenceType` `ACADEMIC_TOPIC` or `ACADEMIC_SUBJECT`, avoiding duplicates for the same day/reference.

## 22. Calendar
`GET /api/academic/calendar` returns assignment and exam calendar items for existing calendar surfaces.

## 23. Career Copilot
Academic weaknesses are exposed as career-context text when a target role exists.

## 24. Roadmap
Academic recommendations link to planner/roadmap-compatible actions but do not duplicate roadmap milestones.

## 25. Notifications
Existing NotificationService is reused for exam approaching, assignment due, and attendance warning messages.

## 26. Achievements
Academic records can support future achievement evaluation. This pass does not award achievements for merely viewing the dashboard.

## 27. XP
XP is awarded by existing Study Planner task completion flows, not by opening academic pages or viewing marks.

## 28. Database
Migration: `backend/db/migrations/2026_part27_academic_command_center.sql`.

Tables: `academic_semesters`, `academic_subjects`, `academic_topics`, `academic_attendance`, `academic_assessments`, `academic_assignments`, `academic_exams`.

## 29. APIs
Primary APIs:

- `GET/POST /api/academic/semesters`
- `POST /api/academic/subjects`
- `GET /api/academic/subjects/{id}`
- `POST /api/academic/topics`
- `POST /api/academic/attendance`
- `POST /api/academic/assessments`
- `POST/PATCH /api/academic/assignments`
- `POST /api/academic/exams`
- `GET /api/academic/dashboard`
- `GET /api/academic/analytics`
- `GET /api/academic/risks`
- `GET /api/academic/calendar`
- `POST /api/academic/ai/analyze`
- `POST /api/academic/ai/study-plan`
- `POST /api/academic/ai/study-plan/accept`
- `POST /api/academic/import/preview`
- `POST /api/academic/import/confirm`

## 30. Authorization
All APIs require authentication. Semester ownership is verified by authenticated user id. Subject, topic, attendance, assessment, assignment, and exam access is authorized through the owned semester.

## 31. Security
The API never trusts frontend `userId`. AI prompts exclude passwords, tokens, database credentials, and authentication material. Import preview validates rows before confirmation and does not overwrite existing records.

## 32. Testing
`AcademicServiceTest` covers creation, attendance percentage and edge cases, mark validation, overdue handling, risk false positives, syllabus completion, exam countdown, AI fallback, study-plan acceptance, and import validation.

## Known Limitations
CGPA history, institution-specific grade-scale configuration UI, full calendar rendering inside a separate calendar page, and browser E2E/mobile validation for `/academic.html` are not claimed unless separately run.
