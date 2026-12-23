# CampusFind API documentation

The running application generates interactive OpenAPI documentation with Springdoc. It is disabled by default and available only when the `dev` Spring profile is active:

- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

Set `JWT_SECRET`, start with `mvn spring-boot:run "-Dspring-boot.run.profiles=dev"`, then use the Swagger **Authorize** button with the bearer token returned by `POST /api/auth/login`. Do not activate the `dev` profile in a deployed environment. Springdoc inspects controller mappings, request/response DTOs, Jakarta validation constraints, HTTP annotations, bearer security requirements, and the shared error envelope.

Protected routes use stateless JWT bearer authentication. Roles are enforced by Spring Security and method-level authorization: regular users submit/cancel their own claims; officers and administrators operate claim review and handovers; only administrators manage accounts, roles, catalog data, and audit logs. Public catalog routes use a privacy-minimized DTO.

Response envelopes are not yet uniform: most auth, item, user, admin, category, and location endpoints return `ApiResponse<T>`, while some claim, handover, and notification routes return DTOs or lists directly. Errors handled centrally return an `ApiResponse` error body; exact HTTP statuses depend on the validation and workflow error.

## Endpoint groups

| Group | Base path | Access |
|---|---|---|
| Registration, login, logout | `/api/auth` | Public; logout revokes a supplied bearer token |
| User profile and password | `/api/users/me` | Authenticated user |
| User, role, verification, audit administration | `/api/admin` | ADMIN |
| Public catalog and item images | `/api/public` | Public; item catalog has a paged route |
| Item reports and image metadata | `/api/items` | Authenticated, owner/operator checks; operational search is OFFICER/ADMIN |
| Categories and active locations | `/api/categories`, `/api/locations` | Public read |
| Catalog administration | `/api/admin/categories`, `/api/admin/locations` | ADMIN |
| Claims and private evidence | `/api/claims` | Claimant ownership checks; review requires OFFICER/ADMIN |
| Receipts and releases | `/api/handovers` | OFFICER/ADMIN |
| Matches | `/api/matches` | Authenticated |
| Notifications | `/api/notifications` | Authenticated and user-scoped |

For endpoint examples, filters, request bodies, and response notes, see [current API reference](../../api/API-Reference.md). Keep Postman collections in `postman/collections/CampusFind Local/` for repeatable requests and regression coverage.

