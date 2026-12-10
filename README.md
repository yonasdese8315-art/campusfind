# CampusFind – University Lost and Found Management System

CampusFind is a web-based system that helps students and staff report, search, track, and recover lost items on the university campus.

CampusFind is a web-based Lost and Found Management System designed to help students, staff, registered guests, and community members report, search, track, claim, and recover lost items within the university campus.

## Objectives
- Provide one central platform for reporting lost items.
- Let users report found items.
- Make searching and tracking items simple.
- Improve item recovery and keep secure records.

## Features
**Users:** register and log in, report lost or found items, search and filter, submit ownership claims, track claim status, manage profile.

## Architecture (Package-by-Feature)

Backend source lives under `src/main/java/com/campusfind/`:

- `config/` — Spring Security, CORS, and startup role seeding (`DataInitializer`)
- `common/` — shared `ApiResponse`, exception types, `GlobalExceptionHandler`, input normalizer, and root health controller
- `auth/` — registration, login, logout, and auth DTOs
- `user/` — `USERS`, `ROLES`, `USER_ROLES`, user profile (`/api/users/me`), and admin user/role management (`/api/admin/users/**`)
- `security/` — `JwtService`, `JwtAuthenticationFilter`, `CustomUserDetails`, `CustomUserDetailsService`, `PasswordConfig`
- `audit/` — `AUDIT_LOGS` entity, service, repository, and `/api/admin/audit-logs`
- Feature folder placeholders for Member 3 & Member 5: `category/`, `location/`, `item/`, `image/`, `matching/`, `history/`, `claim/`, `handover/`, `notification/`

Additional project documentation is in `docs/`.

## Technology Stack

- **Frontend:** Vue 3, Vite, Axios
- **Backend:** Java 25, Spring Boot 3.5, Spring Security (JWT + BCrypt), Spring Data JPA
- **Database:** Microsoft SQL Server (13 entities)
- **Development Tools:** Git, GitHub, Maven, IntelliJ IDEA, VS Code, Postman

## Running and testing the backend locally

### Prerequisites

- JDK 25 and Maven.
- A running SQL Server instance reachable at `localhost:1433` over TCP/IP.
- Run `database/01_create_database.sql` through `database/07_sample_data.sql` in order in SQL Server Management Studio.
- If migrating from an older `campusfind` schema (`affiliation` / `DISABLED`), run `database/08_reconcile_users_schema.sql` first (back up existing data beforehand).
- The Windows account running the backend must have access to the `campusfind` database (Integrated Authentication).

```powershell
mvn spring-boot:run "-Dspring-boot.run.jvmArguments=-Djava.library.path=lib"
```

To run backend unit and security tests:

```powershell
mvn test
```

### Postman smoke test

Import `postman/CampusFind Local.postman_collection.json` into Postman and run its requests in order. Login returns a JWT (`data.token`) used via `Authorization: Bearer {{authToken}}` (and also preserves session context for cookie clients).

## Development Team

| No. | Name | Student ID | Role |
|---|---|---|---|
| 1 | Yonas Dessie | BDU1602845 | Backend: Auth, User Management, Security & Audit Logs |
| 2 | Biruk Endegena | BDU1601150 | Frontend: User Interface |
| 3 | Addisu Aschale | BDU1600835 | Backend: Item Management, Categories, Locations, Images & Matching |
| 4 | Amanuel Assefa | BDU1600906 | Frontend: User Interface |
| 5 | Eyob Assefa | BDU1601454 | Backend: Claims, Handovers & Notifications |

## License
MIT License
