# CampusFind Deployment Guide

This guide covers local development and production. The application does not apply SQL migrations at startup. Follow [database setup](Database-Setup.md) and the [improvement plan](Improvement-Plan.md) before deploying.

## Requirements

- JDK 25-compatible runtime (the Maven compiler targets release 25).
- Maven with required dependencies/plugins already available or network access to Maven Central.
- Microsoft SQL Server and a database created/reconciled using reviewed SQL scripts.
- Node.js compatible with Vite 8 for frontend development/build.

## Backend environment

Configure these environment variables outside the repository:

| Variable | Purpose | Local default/current behavior |
|---|---|---|
| `JWT_SECRET` | HS256 JWT signing secret, at least 32 bytes | Required; startup fails when missing |
| `JWT_EXPIRATION_MS` | JWT lifetime in milliseconds | `86400000` |
| `DB_URL` | SQL Server JDBC URL | Local integrated authentication URL |
| `CORS_ALLOWED_ORIGINS` | Comma-separated allowed browser origins | `http://localhost:5173,http://127.0.0.1:5173` |
| `APP_UPLOAD_DIR` | Base item image directory | `uploads` locally; use durable storage outside the application directory in deployment |
| `CLAIM_EVIDENCE_DIR` | Private claim evidence directory | `uploads/claim-evidence` locally; use private durable storage in deployment |

Set SQL credentials/driver options using a secret manager or deployment environment, not source control. The current URL uses integrated security and trusts the local SQL Server certificate; choose managed credentials and valid TLS for deployment.

### Generate a local JWT key in Windows PowerShell 5.1

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()
Remove-Variable bytes, rng
```

To persist for the current Windows user, use `[Environment]::SetEnvironmentVariable('JWT_SECRET', $secret, 'User')`, then restart IntelliJ/terminal so the process inherits the updated variable. Do not paste the key into source files, screenshots, or chat. Any value shared in a screenshot, terminal transcript, or chat should be rotated.

## Database setup and migration

1. Back up any existing `campusfind` database and verify restore before schema changes.
2. For a new local database, run only `database/00_COMPLETE_SETUP.sql`. See [Database Setup](Database-Setup.md) for existing database upgrades.
3. For an existing database, take and verify a backup, inspect its schema, and apply only needed migrations after rehearsing on a restored copy. Legacy reconciliation may stop if records need manual mapping. The current verify_setup.sql count and token warning are stale; see [Database Setup](Database-Setup.md).
4. Confirm SQL Server tables, indexes, triggers, foreign keys, and status constraints. The application uses `ddl-auto=none` and cannot repair a mismatched schema.
5. Do not point a new developer database setup at production or a data-bearing shared database.

## Start backend

From the repository root, with the required environment set:

```powershell
mvn spring-boot:run
```

The Maven Spring Boot plugin must be available in the local Maven cache or downloadable. If the network is blocked, resolve Maven repository access/cache before treating a plugin-prefix error as an application error.

## Frontend

```powershell
cd frontend
npm install
npm run build
npm run dev
```

Set `VITE_API_BASE_URL` when the frontend should call a backend URL other than the Vite proxy/default `/api`. Configure the production origin in `CORS_ALLOWED_ORIGINS`.

## Local API documentation

Swagger UI and the OpenAPI JSON are available only with the dev profile. Start the backend with:

    mvn spring-boot:run "-Dspring-boot.run.profiles=dev"

Then open http://localhost:8080/swagger-ui/index.html. Do not enable the dev profile in production.
## Production checklist

- Require the JWT secret with no source fallback and rotate old secrets.
- Use TLS, secure/HttpOnly cookie settings if cookies authenticate, and an explicit CSRF strategy.
- Use a least-privilege SQL Server account; disable sample-data and development initialization behavior.
- Configure durable storage and backup/retention for item images and claim evidence; evidence must remain private.
- Limit upload sizes at both reverse proxy and Spring settings; validate actual content signatures.
- Restrict CORS to deployed frontend origins; do not use wildcards with credentials.
- Add rate limiting, monitoring, health checks, structured logs, and tested database/file backups.
- Swagger UI and OpenAPI are disabled by default and permitted only under the `dev` profile. Do not activate that profile in a deployed environment.
- Smoke-test auth, public browse, role access, claims, handovers, upload permissions, notifications, and database persistence on a disposable/staging dataset.



