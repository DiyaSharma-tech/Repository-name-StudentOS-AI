# StudentOS-AI Spring Boot Application

This is the canonical StudentOS-AI backend and static frontend. Use the repository root
`README.md` for setup, security, Docker, migrations, tests, monitoring, and deployment.

Quick development start after exporting the required environment variables:

```powershell
mvn clean test
mvn spring-boot:run
```

Application: `http://localhost:8081/login.html`
Health: `http://localhost:8081/actuator/health`
Swagger (development only): `http://localhost:8081/swagger-ui.html`
