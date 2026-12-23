# Getting Started

## Requirements

- JDK 25.
- Maven compatible with the project POM.
- Microsoft SQL Server.
- Node.js compatible with the Vite version in frontend/package.json.
- SQL Server Management Studio or sqlcmd for database scripts.

## Database

For a new local database, open and execute only `database/00_COMPLETE_SETUP.sql` in SSMS. It includes the conversation, support, password recovery and login-attempt tables.

Do not run the fresh setup against an existing database. Back up and rehearse on a restored copy, then use the reviewed migration sequence in [Database Setup](Database-Setup.md). Hibernate schema generation is disabled, so startup will not create missing tables or columns.

## Backend

Open PowerShell in the repository root. Generate a local JWT signing secret for this terminal session:

    $bytes = New-Object byte[] 32
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    $rng.GetBytes($bytes)
    $env:JWT_SECRET = [Convert]::ToBase64String($bytes)
    $rng.Dispose()
    Remove-Variable bytes, rng

The default DB_URL uses SQL Server integrated authentication at localhost:1433. Set DB_URL in the same terminal if your SQL Server connection differs.

Password reset emails require `EMAIL_USERNAME`, `EMAIL_PASSWORD`, and `EMAIL_FROM` to be configured with an SMTP account. Set `FRONTEND_BASE_URL` when the frontend is hosted somewhere other than `http://localhost:5173`. Keep mail credentials out of source control.

For local work without SMTP, `START.bat` enables a development-only one-time reset link. The backend returns that link only for requests received from the local machine. If you start Spring Boot another way, set `PASSWORD_RESET_DEV_LINK_ENABLED=true` for the local backend process. Leave this option disabled for shared or deployed servers; those should send the link by email.

Start Spring Boot:

    mvn spring-boot:run

The backend listens on http://localhost:8080 by default.

## Frontend

Open a second terminal:

    cd frontend
    npm ci
    npm run dev

Vite displays the local URL, normally http://localhost:5173. The START.bat helper opens both servers, but it does not create JWT_SECRET or configure SQL Server; set the environment first.

## Local verification

Backend tests:

    mvn test

Frontend tests and production build:

    cd frontend
    npm test
    npm run build

Use a disposable database for API requests that create or modify records. Do not commit JWT secrets, local environment files, uploads, or Maven caches.
