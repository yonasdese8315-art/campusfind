# CampusFind Requirements Summary

## User Categories (`user_type`)
- `STUDENT`: Registered university student
- `STAFF`: University employee (lecturers, administrative and security personnel)
- `GUEST`: Registered temporary campus visitor
- `EXTERNAL`: Non-university community member

## System Roles (`ROLES`)
- `USER`: Normal reporting, searching, claiming, and profile management
- `OFFICER`: Claim review, verification, and item handover recording
- `ADMIN`: User account status management, role assignment, category/location administration, and audit monitoring

## Key Security & Business Rules
- Emails are unique and normalized to lowercase.
- Passwords are stored using `BCryptPasswordEncoder`; `passwordHash` is never returned in API responses.
- Registration always assigns only the `USER` role; `OFFICER` and `ADMIN` roles can only be assigned by an `ADMIN`.
- Ordinary profile updates (`PUT /api/users/me`) cannot change roles or account status.
- Office receipt and physical return are separate events. A `RECEIVED` handover has no claim and moves a FOUND report to `IN_OFFICE`; an approved claim may then have one verified `RELEASED` handover, which moves the report to `RETURNED`.
- Administrative status/role changes and registrations are recorded in `AUDIT_LOGS`.
