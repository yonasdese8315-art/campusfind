# Getting Started and Deployment

## Requirements

- JDK 25 and Maven compatible with the project POM
- Microsoft SQL Server and SSMS or sqlcmd
- Node.js compatible with the Vite version in frontend/package.json

## Local setup

1. For a new database, run only `database/00_COMPLETE_SETUP.sql` in SSMS. For an existing database, follow the [Database Guide](database/Database-Guide.md) before applying changes.
2. Set the backend environment variables in the terminal that starts Spring Boot. The default DB_URL uses Windows integrated authentication at localhost:1433. Set DB_URL if your instance differs.
3. Start the backend from the repository root with `mvn spring-boot:run`.
4. In a second terminal, run the commands below.

```powershell
cd frontend
npm ci
npm run dev
```

The local defaults are http://localhost:8080 and http://localhost:5173. START.bat can start both processes after configuration. Avoid starting a second copy if the ports are already in use.

## Backend configuration

| Variable | Purpose |
|---|---|
| JWT_SECRET | Required signing secret, at least 32 bytes. |
| JWT_EXPIRATION_MS | Token lifetime in milliseconds. |
| DB_URL | SQL Server JDBC connection URL. |
| CORS_ALLOWED_ORIGINS | Comma-separated allowed frontend origins. |
| APP_UPLOAD_DIR, CLAIM_EVIDENCE_DIR | Image and private evidence storage locations. |
| EMAIL_USERNAME, EMAIL_PASSWORD, EMAIL_FROM | Mail delivery configuration. |
| FRONTEND_BASE_URL | Public frontend address used in reset links. |

Generate a local signing key in PowerShell without committing it:

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()
Remove-Variable bytes, rng
```

Keep secrets out of source control and screenshots. The default SMTP configuration uses Gmail on port 587 with STARTTLS. Use an app password where required. For local testing START.bat enables PASSWORD_RESET_DEV_LINK_ENABLED, which can return a reset link to loopback requests for an active account. Never enable this option on a shared or deployed server. Configure a mail provider for real password recovery.

Set VITE_API_BASE_URL when the frontend must call a backend address other than the default Vite proxy.

For Brevo, run `./scripts/setup/setup-email.ps1` from PowerShell, choose option 1, and enter the sender address verified in Brevo. Restart the backend after configuration. The helper saves EMAIL_FROM and the API key as Windows user environment variables.

## Build and verify

Run `mvn test` from the root. In frontend, run `npm test` and `npm run build`. See [Testing](Testing.md) for dated results and limitations.

For local Swagger UI, start with the dev profile using `mvn spring-boot:run "-Dspring-boot.run.profiles=dev"`, then open http://localhost:8080/swagger-ui/index.html. Do not enable the dev profile in production.

## Deployment checklist

- Use TLS, managed secrets, a least-privilege SQL account and explicit CORS origins.
- Use durable storage with private access for claim evidence. Back up the database and files and test restoration.
- Review upload limits, rate limiting, monitoring, log retention and health checks.
- Verify schema compatibility and run role, claim, handover and notification smoke tests in staging.
