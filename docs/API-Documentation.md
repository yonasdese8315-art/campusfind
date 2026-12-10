# CampusFind API Documentation

All JSON responses use `ApiResponse<T>`:

```json
{
  "success": true,
  "message": "...",
  "data": {},
  "timestamp": "2026-12-08T10:00:00"
}
```

## Authentication & User Management (Member 1)

### Auth (`/api/auth`)
- `POST /api/auth/register` — Public. Registers a new account with `USER` role (`userType`: `STUDENT`, `STAFF`, `GUEST`, or `EXTERNAL`). Returns `201 Created`.
- `POST /api/auth/login` — Public. Validates credentials via BCrypt and returns a Bearer JWT token (`data.token`) plus `data.user` (and sets session context for cookie clients).
- `POST /api/auth/logout` — Public. Clears security context and invalidates any HTTP session (`204 No Content`).

### User Profile (`/api/users`) — Authenticated (`USER`, `OFFICER`, `ADMIN`)
- `GET /api/users/me` — Returns current user's profile (`UserResponse`, never includes `passwordHash`).
- `PUT /api/users/me` — Updates `fullName`, `email` (resets `emailVerified` when changed and enforces uniqueness), `phone` (resets `phoneVerified` when changed), and `userType`. Cannot change `roles` or `accountStatus`.
- `PUT /api/users/me/password` — Validates `currentPassword`, hashes `newPassword` with BCrypt, and records `PASSWORD_CHANGED` in `AUDIT_LOGS`.

### Admin User, Role & Audit Management (`/api/admin`) — `ADMIN` role required
- `GET /api/admin/users` — Lists all users and assigned roles (optional query params: `status`, `userType`).
- `GET /api/admin/users/{id}` — Gets one user by ID.
- `PUT /api/admin/users/{id}/status` (also `PATCH`) — Updates `accountStatus` (`ACTIVE`, `INACTIVE`, `SUSPENDED`) and logs `UPDATE_USER_STATUS` in `AUDIT_LOGS`.
- `PUT /api/admin/users/{id}/roles` — Replaces roles (`USER`, `OFFICER`, `ADMIN`) and logs `UPDATE_USER_ROLES` in `AUDIT_LOGS`.
- `PUT /api/admin/users/{id}/verification` (also `PATCH`) — Updates `emailVerified` and/or `phoneVerified` and logs `UPDATE_USER_VERIFICATION` in `AUDIT_LOGS`.
- `GET /api/admin/audit-logs` — Lists administrative and system audit records (optional query params: `action`, `actorUserId`).

## Security Route Protection
- Public: `/`, `/error`, `/api/auth/**`, `/api/public/**`, `GET /api/categories/**`, `GET /api/locations/**`
- Officer or Admin: `/api/officer/**`
- Admin only: `/api/admin/**`
- Authenticated: `/api/users/**`, `/api/items/**`, `/api/claims/**`, `/api/handovers/**`, `/api/notifications/**`, `/api/matches/**`
