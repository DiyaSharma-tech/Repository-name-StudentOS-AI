# Part 14 Architecture And Production Readiness

## Dependency Map

Static frontend -> `api.js` -> Spring MVC controllers -> services (`@Transactional` where
state changes) -> Spring Data repositories/JdbcTemplate parameter binding -> MySQL.
`JwtAuthenticationFilter` validates signature, issuer, expiration, and subject, reloads the
user, and establishes RBAC authorities. AI provider adapters are optional and isolated from
authentication/database availability. Scheduled opportunity reminders persist through the
notification service. Resume uploads are size/type checked and stored outside static assets.

The repository contains 38 entity files, 77 repository-related files, 65 service-related
files, 15 controller files, and 108 DTO-related files. Parts 9-13 have ordered SQL migrations;
Part 12 was added during this audit from the live schema contract.

## Security

- Stateless bearer JWT with a 64-byte minimum Base64 key, required issuer, expiration, and DB user reload.
- BCrypt passwords; refresh tokens and OTP values are stored hashed by existing services.
- Exact-origin credentialed CORS, CSP, frame denial, MIME sniff prevention, referrer policy, and production HSTS.
- Secure/HttpOnly/SameSite refresh cookies in production.
- Authentication, OTP, module, AI, community, opportunity, interview, and admin throttles.
- DTO validation, parameterized persistence, DTO responses, upload limits/type allowlist, and audit logging.

CSRF remains disabled because mutation APIs authenticate using an `Authorization` bearer
header and do not derive API authentication from ambient cookies. The refresh cookie is
restricted to `/api/auth`, HttpOnly, SameSite, and Secure in production.

## Operations

The multi-stage container builds with Java 21 and runs as a non-root user on a minimal JRE.
Compose keeps MySQL private and persists DB/uploads in named volumes. Actuator exposes health,
info, and Prometheus metrics; production health hides details. Alert on availability, 5xx/error
rate, authentication failures, p95 latency, AI failures, disk, and Hikari pool exhaustion.

## Known Limitations

- SQL migrations are ordered manual scripts, not Flyway/Liquibase. Apply once and record them in deployment history.
- Full Testcontainers coverage is not present; real-MySQL validation is documented in the test report.
- Some broad community searches currently load data before in-memory filtering/paging and should be replaced by repository pagination as data volume grows.
- The development OTP provider is intentionally unsuitable for production; configure a real provider.
- AI E2E behavior depends on external provider credentials and availability.
