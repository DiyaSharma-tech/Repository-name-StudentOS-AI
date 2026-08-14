# Part 14 Test Report

This file records executed evidence only. It is updated after the final clean build and runtime checks.

| Test | Expected | Actual | Status | Evidence |
|---|---|---|---|---|
| Compile after hardening | No compilation errors | Passed | PASS | `mvn -DskipTests compile` |
| Unit test suite | All tests pass | 17 passed, 0 failed | PASS | Maven Surefire |
| Production package | Executable JAR | Build succeeded | PASS | `mvn clean package` |
| MySQL startup/persistence | Healthy connection and real reads | MySQL 8.0.44, health UP | PASS | Actuator and authentication APIs |
| Email/password authentication | 200 and usable JWT | 200; `/api/auth/me` 200 | PASS | Existing student account |
| Phone mock-OTP authentication | Send and verify 200 | 200 / 200 | PASS | Existing student account |
| Student admin access | 403 | 403 | PASS | `/api/admin/users` |
| Missing/invalid JWT | 401 JSON | 401 with timestamp/error/path | PASS | `security-smoke.mjs` |
| Unknown CORS origin | Not allowed | No allow-origin response | PASS | Preflight response |
| Security headers | Present | CSP/frame/MIME/referrer headers present | PASS | 401 response headers |
| Authentication rate limit | 429 with retry hint | Attempt 11 returned 429 + Retry-After | PASS | Live login requests |
| Health performance smoke | 0 failures | 100 requests, 10 concurrent, p95 254 ms | PASS | `performance-smoke.mjs` |
| OpenAPI | Bearer scheme and paths | 185 paths; HTTP bearer scheme | PASS | `/v3/api-docs` |
| Frontend desktop/mobile | No overflow or console errors | Desktop and 390x844 passed | PASS | In-app browser |
| Database integrity | No duplicate identities | 77 tables, 99 FKs, 286 indexes; 0 duplicate email/phone | PASS | MySQL metadata queries |
| Docker Compose syntax | Valid resolved config | Docker CLI unavailable | NOT TESTED | Docker not installed/on PATH |
| Docker image build | Successful non-root image | Docker CLI unavailable | NOT TESTED | Docker not installed/on PATH |
| Backup creation/restore | Restorable isolated copy | 77/77 tables and 7/7 users matched | PASS | Temporary restore database, removed |
| External AI live E2E | Controlled provider behavior | Not executed | NOT TESTED | External credentials/availability |
