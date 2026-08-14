# StudentOS-AI — Unified Career & Intelligence Platform

StudentOS-AI is a comprehensive, production-ready student operating system and AI-powered career intelligence platform. It integrates authentication, student identity, skill analytics, roadmaps, coding practice, resume ATS analysis, mock interviews, placement workflows, opportunities marketplace, tech news intelligence, community networks, personalized AI copilot, activity tracking, notifications, and administrative platform controls into a single high-performance system.

The canonical backend is a **Java 21 Spring Boot** application in `backend/` with **Spring Data JPA**, **Hibernate**, and **Spring Security (JWT)** backed by **MySQL 8**. The frontend is a lightweight, responsive vanilla **HTML/CSS/JavaScript** suite served directly from the backend.

---

## 1. System Architecture

```text
Browser (HTML/CSS/JavaScript)
       │ HTTPS / REST API
       ▼
Spring Security & JWT Authentication Filter
       │ Authenticated UserPrincipal & Roles
       ▼
REST Controllers (com.studentos.*)
       │ Service & Transaction Layer
       ▼
Domain Services (Cross-Module Intelligence & Automation)
 ├── Personalization & Recommendation Engine (Part 21)
 ├── Activity & User Event Tracking (Part 22)
 ├── Notification & Communication Engine (Part 23)
 ├── AI Mentor & Copilot Service (Part 17)
 ├── Opportunity Marketplace & Application Lifecycle (Part 14)
 ├── Community & Discussion System (Part 16)
 ├── Tech & Career News Intelligence (Part 15)
 └── Placement Management & Analytics (Part 10 & 18)
       │ JPA Entities & Repositories
       ▼
MySQL 8 Production Database (Full Referential Integrity & Optimized Composite Indexes)
```

---

## 2. Platform Modules & Part Inventory (Parts 1–24)

- **Part 1–8: Core StudentOS Modules** — Profile, Roadmaps, Classroom, Coding Practice, Resume Builder, ATS Scoring, AI Mentor, Achievements & XP.
- **Part 9: Mock Technical Interview System** — AI interview simulator with rubric evaluation and scoring.
- **Part 10: Placement Management** — Campus placement drives, target companies, and readiness tracking.
- **Part 11–14: Opportunities Marketplace** — Internships, jobs, hackathons with search, match scoring, and application state machine.
- **Part 15: Tech & Career News Feed** — Aggregated developer and career intelligence with bookmarks and personalization.
- **Part 16: Student Community & Discussion** — Category discussions, Q&A, upvoting, accepted answers, moderation, and reporting.
- **Part 17: Unified AI Copilot** — Context-aware AI assistant grounded on student's real skills, goals, ATS scores, and applications.
- **Part 18: Centralized Admin Panel** — User administration, content moderation, analytics, and audit logging.
- **Part 19: Security & JWT Identity** — Dual-identifier login (Email/Phone), BCrypt hashing, JWT revocation, and session security.
- **Part 20: MySQL Architecture & Performance** — Optimized database schema, composite indexes, and data integrity audits.
- **Part 21: Cross-Module AI Personalization** — Deterministic skill gap analysis, daily priorities, and weekly study plans.
- **Part 22: Activity & Event Tracking** — Controlled event taxonomy, client-spoofing defense, and conversion analytics.
- **Part 23: Notification & Communication System** — Multi-channel in-app alerts, priority queues, user preferences, and admin broadcasts.
- **Part 24: Final End-to-End Integration** — Comprehensive integration testing, failure isolation, and production readiness.

For the story-level delivery sequence from User Story 01 through User Story 30, see [`docs/USER_STORY_EXECUTION_FLOW.md`](docs/USER_STORY_EXECUTION_FLOW.md).

---

## 3. Prerequisites

- **Java Development Kit**: JDK 21+
- **Build Tool**: Apache Maven 3.9+
- **Database**: MySQL 8.0+
- **Web Browser**: Modern Chromium, Firefox, or Safari

---

## 4. Environment Variables & Configuration

Create a `.env` file from `.env.example` with the following environment variables:

| Variable | Description | Example |
| :--- | :--- | :--- |
| `DB_HOST` | MySQL database host | `localhost` |
| `DB_PORT` | MySQL database port | `3306` |
| `DB_NAME` | MySQL database name | `studentos_ai` |
| `DB_USERNAME` | MySQL user | `root` |
| `DB_PASSWORD` | MySQL password | `Secret123!` |
| `JWT_SECRET` | Base64-encoded 64-byte secret key | `MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDEyMw==` |
| `JWT_ISSUER` | JWT token issuer | `studentos-ai` |
| `JWT_EXPIRATION_MS` | Access token lifespan (ms) | `86400000` (24h) |
| `AI_PROVIDER_KEY` | Optional LLM API Key (OpenAI/Groq/Gemini) | `sk-...` |

---

## 5. Database Setup & Migration Sequence

Apply the base schema followed by all incremental migrations in `backend/db/migrations/`:

```sql
SOURCE backend/db/schema.sql;
SOURCE backend/db/migrations/2026_part9_interview_scores.sql;
SOURCE backend/db/migrations/2026_part10_placement.sql;
SOURCE backend/db/migrations/2026_part11_opportunities.sql;
SOURCE backend/db/migrations/2026_part12_community.sql;
SOURCE backend/db/migrations/2026_part13_admin.sql;
SOURCE backend/db/migrations/2026_part14_opportunities.sql;
SOURCE backend/db/migrations/2026_part15_news.sql;
SOURCE backend/db/migrations/2026_part16_community.sql;
SOURCE backend/db/migrations/2026_part17_ai_assistant.sql;
SOURCE backend/db/migrations/2026_part18_admin.sql;
SOURCE backend/db/migrations/2026_part19_security.sql;
SOURCE backend/db/migrations/2026_part20_db_optimization.sql;
SOURCE backend/db/migrations/2026_part21_recommendations.sql;
SOURCE backend/db/migrations/2026_part22_activity.sql;
SOURCE backend/db/migrations/2026_part23_notifications.sql;
```

---

## 6. Single-Command Startup & Scripts

### 🚀 One-Command Launch (Recommended)
```powershell
.\run.ps1
```
This single command checks MySQL, launches Spring Boot with the active `dev` profile, verifies health endpoints, and prints the live URLs.

### 🛠️ Helper Scripts
- **Status Check**: `.\status.ps1` — Inspects MySQL connectivity, Tomcat port 8081, and Actuator health.
- **Stop Server**: `.\stop.ps1` — Gracefully terminates the running server on port 8081.
- **View Logs**: `.\logs.ps1` — Streams recent application log output.
- **Reset Environment**: `.\reset.ps1` — Resets local development database if needed.

### Running the Test Suite
```powershell
cd backend
mvn test "-Dspring.profiles.active=test"
```
*Current test suite: 149/149 tests passing (100% pass rate).*

---

## 7. Key REST API Summary

### Authentication (`/api/auth`)
- `POST /api/auth/register` — Register student account (Email & Phone verification).
- `POST /api/auth/login` — Login with Email or Phone and password.
- `GET /api/auth/me` — Current authenticated user profile & roles.
- `POST /api/auth/change-password` — Update account password.
- `POST /api/auth/logout` — Invalidate JWT session.

### Personalization & Recommendations (`/api/recommendations`)
- `GET /api/recommendations` — Unified recommendations across skills, opportunities, news, and communities.
- `GET /api/recommendations/daily` — Today's prioritized actionable tasks.
- `GET /api/recommendations/skills` — Detected skill gaps and tailored learning suggestions.

### Activity & Behavior Tracking (`/api/activity`)
- `POST /api/activity/events` — Record validated client events (with server-only event defense).
- `GET /api/activity/me` — Paginated user activity timeline grouped by date.
- `GET /api/activity/admin/analytics` — Admin conversion funnels (DAU, WAU, MAU, Funnels).

### Notifications & Communication (`/api/notifications`)
- `GET /api/notifications` — Paginated inbox with unread filter.
- `GET /api/notifications/unread-count` — Unread count for UI badges.
- `PATCH /api/notifications/{id}/read` — Mark notification read (IDOR protected).
- `PATCH /api/notifications/read-all` — Mark all user notifications read.
- `GET/PUT /api/notifications/preferences` — Manage user notification category settings.
- `POST /api/admin/notifications/broadcast` — Admin platform-wide announcement broadcast.

### AI Assistant & Copilot (`/api/ai-assistant`)
- `POST /api/ai-assistant/chat` — Conversational copilot grounded on live student database state.

---

## 8. Backup and Disaster Recovery

### Database Backup
```bash
mysqldump -u root -p --single-transaction --routines --triggers studentos_ai > backup_$(date +%Y%m%d_%H%M%S).sql
```

### Database Restore
```bash
mysql -u root -p studentos_ai < backup_YYYYMMDD_HHMMSS.sql
```

### Failure Isolation Strategy
- **AI Outages**: If the AI provider is unavailable, rule-based deterministic fallback engines guarantee that skill gaps, recommendations, and study roadmaps continue uninterrupted.
- **Notification Failures**: Non-critical notification failures are isolated and will never abort core transactions (e.g. applications, registrations, password changes).
