# CampusFind API Documentation

**Base URL:** `http://localhost:8080/api` (local default)  
**Authentication:** Stateless bearer JWT for protected routes. Logout revokes the submitted token until its expiry.  
**Response note:** Most item/auth/user/admin/location/notification endpoints return `{ "success", "message", "data", "timestamp" }`. Claim and handover controllers currently return bare DTOs/lists. Do not assume all JSON uses one envelope.

`{id}` means an integer database ID; `{publicId}` means UUID. Internal `ItemResponse` and `ClaimResponse` include private fields. Public catalog reads use `PublicItemResponse`, which omits internal IDs, reporter identity, detailed room/location data, and claim metadata.

## Authentication

| Method | Path | Access | Request / result |
|---|---|---|---|
| POST | `/auth/register` | Public | Register DTO; `201`, returns user profile and assigns USER |
| POST | `/auth/login` | Public | Login DTO; `200`, returns JWT token, expiry, user |
| POST | `/auth/logout` | Public endpoint; revokes bearer token when supplied | `204`; clears request security context |

Register request:

```json
{
  "fullName": "Student Example",
  "email": "student@example.edu",
  "password": "Use-A-Strong-Password!",
  "phone": "+251911000000",
  "userType": "STUDENT"
}
```

Login request and successful response:

```json
{ "email": "student@example.edu", "password": "Use-A-Strong-Password!" }
```

```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "token": "<JWT>",
    "tokenType": "Bearer",
    "expiresInMs": 86400000,
    "user": { "userId": 12, "email": "student@example.edu", "roles": ["USER"] }
  },
  "timestamp": "<server timestamp>"
}
```

For protected requests, send `Authorization: Bearer <token>`.

## Password recovery

| Method | Path | Access |
|---|---|---|
| POST | `/auth/forgot-password` | Public |
| POST | `/auth/reset-password` | Public, valid single-use token |
| POST | `/auth/password-reset/request-otp` | Public |
| POST | `/auth/password-reset/verify-otp` | Public |
| POST | `/auth/password-reset/resend-otp` | Public |
| POST | `/auth/password-reset/reset-with-otp` | Public, verified code required |

The reset link expires after 15 minutes. Mail delivery must be configured for real users. See [Getting Started](../Getting-Started.md) for local configuration.

## User profile and administration

| Method | Path | Access | Purpose |
|---|---|---|---|
| GET | `/users/me` | Authenticated | Current user's profile |
| PUT | `/users/me` | Authenticated | Update name/contact/user type; does not accept roles/status |
| PUT | `/users/me/password` | Authenticated | Change password |
| GET | `/admin/users` | ADMIN | List/filter users (currently unpaged) |
| GET | `/admin/users/{id}` | ADMIN | Read user by ID |
| PUT/PATCH | `/admin/users/{id}/status` | ADMIN | Update account status |
| PUT | `/admin/users/{id}/roles` | ADMIN | Replace assigned roles |
| PUT/PATCH | `/admin/users/{id}/verification` | ADMIN | Set verification flags |
| GET | `/admin/audit-logs` | ADMIN | Read/filter audit entries (currently unpaged) |

## Items and images

| Method | Path | Access today | Purpose / query |
|---|---|---|---|
| POST | `/items` | Authenticated | Create lost/found report; `201` |
| GET | `/items` | OFFICER or ADMIN | Operational search; `reportType`, `status`, `categoryId`, `locationId`, `fromDate`, `toDate`, `keyword` |
| GET | `/public/items` | Public | Search active LOST/FOUND/IN_OFFICE reports using a privacy-minimized response and the same query filters |
| GET | `/public/items/page` | Public | Database-filtered, stable page of public catalog results (`page` defaults to 0, `size` defaults to 12 and is limited to 50, `order` is `newest` or `oldest`) |
| GET | `/public/items/{publicId}` | Public | Read one active report using the minimized response |
| GET | `/items/my` | Authenticated | Current user's reports |
| GET | `/items/{id}` | Owner, OFFICER, or ADMIN | Read report by integer ID with the internal response |
| GET | `/items/public/{publicId}` | Owner, OFFICER, or ADMIN | Legacy authenticated UUID read route; use `/public/items/{publicId}` for catalog reads |
| PUT | `/items/{id}` | Authenticated + owner/officer check | Update item details |
| PUT/PATCH | `/items/{id}/status` | OFFICER or ADMIN | Close an eligible report, or set an approved FOUND report to CLAIMED; RETURNED is reserved for a recorded handover |
| DELETE | `/items/{id}` | Authenticated + owner/officer check | Archive an eligible report as CLOSED; retains linked history and audit data |
| POST | `/items/{reportId}/images` | Authenticated + owner/officer/admin | Multipart `file`, max 5 MB; MIME header and JPEG/PNG/WEBP signatures are checked |
| GET | `/items/{reportId}/images` | Authenticated today | List image metadata |
| GET | `/public/item-images/{fileName}` | Public | Image bytes; UUID filename, 1-day public cache |

The Vue catalog uses the paged public route. Terminal reports are excluded from public search/detail; operational lists remain restricted to OFFICER/ADMIN. The legacy unpaged list route remains for compatibility.

Create-item request and simplified response:

```http
POST /api/items
Authorization: Bearer <token>
Content-Type: application/json
```

```json
{
  "itemName": "Black backpack",
  "description": "Small mark on the front pocket",
  "reportType": "LOST",
  "categoryId": 2,
  "locationId": 4,
  "locationDetail": "Near the library entrance",
  "incidentDate": "2026-12-15"
}
```

```json
{
  "success": true,
  "message": "Item report created",
  "data": { "reportId": 101, "publicId": "<UUID>", "reportType": "LOST", "status": "LOST" },
  "timestamp": "<server timestamp>"
}
```

## Categories and locations

| Method | Path | Access | Purpose |
|---|---|---|---|
| GET | `/categories`, `/categories/{id}` | Public | Category lookup |
| POST/PUT/DELETE | `/admin/categories[/\{id\}]` | ADMIN | Category management |
| GET | `/locations`, `/locations/config`, `/locations/{id}` | Public | Active locations and campus config |
| GET/POST | `/admin/locations` | ADMIN | List/create locations |
| PUT/PATCH/DELETE | `/admin/locations/{id}` or `/admin/locations/{id}/status` | ADMIN | Update, activate/deactivate, delete |

Seeded locations are illustrative; confirm the real campus directory before production.

## Claims and evidence

| Method | Path | Access | Purpose |
|---|---|---|---|
| POST | `/claims/reports/{reportPublicId}` | USER | Submit claim with verification answer |
| GET | `/claims/me` | Authenticated | Current user's claims |
| GET | `/claims/{claimPublicId}` | Owner, OFFICER, or ADMIN | Read own claim or operational detail |
| GET | `/claims/pending` | OFFICER or ADMIN | Pending queue |
| GET | `/claims/reports/{reportPublicId}` | OFFICER or ADMIN | Claims for one report |
| PATCH | `/claims/{claimPublicId}/review` | OFFICER or ADMIN | Approve/reject with optional note; claimant self-review is rejected |
| PATCH | `/claims/{claimPublicId}/cancel` | USER | Cancel own pending claim |
| GET/POST | `/claims/{claimPublicId}/evidence` | USER/OFFICER/ADMIN at controller; service further restricts | List/upload private evidence (5 MB max; JPEG/PNG/PDF MIME and file signatures checked) |
| GET | `/claims/{claimPublicId}/evidence/{evidenceId}/download` | Same as evidence | Download evidence after claim access check |

An officer first records a RECEIVED handover for an active FOUND report, moving it to IN_OFFICE. Claimants may then submit a claim. Approval moves the report to CLAIMED and records history; it does not mark it returned. A verified RELEASED handover moves it to RETURNED and closes other pending claims with notifications. `IN_OFFICE` is represented in the SQL status check.

Submit-claim request and simplified response (the response is currently a bare DTO):

```http
POST /api/claims/reports/<report-public-uuid>
Authorization: Bearer <token>
Content-Type: application/json
```

```json
{ "verificationAnswer": "The item has a blue mark under the case." }
```

```json
{ "publicId": "<claim-uuid>", "reportPublicId": "<report-uuid>", "status": "PENDING" }
```

Review request example:

```json
{ "decision": "APPROVED", "reviewNote": "Ownership evidence checked in person." }
```

## Matching, handovers, notifications, and audit

| Method | Path | Access | Purpose |
|---|---|---|---|
| GET | `/matches?reportId={public UUID}` | Authenticated | Candidate matches for report |
| POST | `/handovers` | OFFICER or ADMIN | Record RECEIVED or RELEASED handover; release requires prior receipt, an approved claim, and verified identity |
| GET | `/handovers/reports/{reportPublicId}` | OFFICER or ADMIN | Handover history for report |
| GET | `/handovers/me` | OFFICER or ADMIN | Current operator's handovers |
| GET | `/notifications` | Authenticated | Current user's notification history |
| GET | `/notifications/unread-count` | Authenticated | Unread count |
| PATCH | `/notifications/{id}/read` | Authenticated | Mark own notification read |
| PATCH | `/notifications/read-all` | Authenticated | Mark own notifications read |
| GET | `/admin/audit-logs` | ADMIN | Audit listing and filters |

## Case-linked conversations

All conversation endpoints require an authenticated bearer token. Only OFFICER can create a conversation. A create request identifies one case by public UUID and includes the first message; participant emails are not accepted.

| Method | Path | Access | Purpose |
|---|---|---|---|
| GET | /conversations | Authenticated member | List the signed-in user's conversations. |
| POST | /conversations | OFFICER | Create or reuse a conversation linked to claimId or itemReportId. |
| GET | /conversations/{publicId} | Conversation member | Read case information and message history. |
| POST | /conversations/{publicId}/messages | Conversation member | Send a message while the case remains open. |

For a claim, the other participant is its claimant. For a found report, the other participant is its finder. The officer and that participant are members. Finder and claimant conversations remain separate. Responses expose only participant full name and role. Sending is blocked for rejected, closed or returned cases, while history remains readable. See the [System Guide](../System-Guide.md).

## Public support messages

| Method | Path | Access | Purpose |
|---|---|---|---|
| POST | /support-messages | Public; registration not required | Submit a name, reply email, subject, message, and optional case reference. |
| GET | /support-messages | OFFICER or ADMIN | Read the staff inbox. |
| PATCH | /support-messages/{publicId}/status | OFFICER or ADMIN | Set NEW, IN_PROGRESS, or RESOLVED. |

The public submit response does not expose inbox contents. Staff-only responses include sender contact information so staff can reply. Do not send ownership evidence through this public form; use private claim evidence. Migration 18 creates the SUPPORT_MESSAGES table.
## Error responses and testing limits

Central exception handling maps validation/bad request, authentication, authorization, not-found, conflict, unsupported method, and unexpected errors to JSON. Exact body varies between framework `ResponseStatusException` and common exception handlers; normalize this contract before treating error examples as stable.

## Interactive docs

Swagger UI and `/v3/api-docs` are available only with the `dev` profile. See [Getting Started](../Getting-Started.md) for startup instructions. Springdoc derives request and response models from controller DTOs and validation annotations. Error response bodies may differ by exception type; see the error notes above. Keep the Postman collections as the repeatable request suite.

No Postman mutation tests were run against the local database during audit. They can create/update persistent users, reports, roles, claims, and notifications. Run the expanded collection only against a disposable database with test credentials and cleanup.




