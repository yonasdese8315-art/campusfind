# CampusFind User Hierarchy and Permissions

## Two separate concepts

| Concept | Values | Meaning |
|---|---|---|
| User type / affiliation | `STUDENT`, `STAFF`, `GUEST`, `EXTERNAL` | Describes the person's campus affiliation; it does not grant administrative permissions |
| System role | `USER`, `OFFICER`, `ADMIN` | Grants application permissions and is stored through `USER_ROLES` |

Registration assigns the `USER` role. A user can update their profile affiliation, name, and contact fields; the profile DTO does not accept roles or account status. Role changes are ADMIN-only.

## Intended permission matrix

| Capability | USER | OFFICER | ADMIN |
|---|:---:|:---:|:---:|
| Create lost/found reports | Yes | Yes | Yes |
| Browse public item information | Yes | Yes | Yes |
| Edit/delete own eligible report | Yes | Yes | Yes |
| Edit another user's report | No | Operationally authorized | Operationally authorized |
| Submit and view own claims | Yes | Yes | Yes |
| Review claims | No | Yes | Yes |
| Access own claim evidence | Yes | Yes | Yes |
| Access others' claim evidence | No | Yes, relevant workflows | Yes, relevant workflows |
| Record handovers | No | Yes | Yes |
| Manage locations/categories | No | No | Yes |
| Manage users/account state | No | No | Yes |
| Assign/revoke roles | No | No | Yes |
| View audit logs | No | No | Yes |

Apply backend checks for every capability. Vue navigation guards and hidden buttons are not security controls.

## Current implementation differences

- Item list and details are authenticated although frontend catalog routes are public.
- Claim review, pending queue, report claims, handovers, and item status currently require exact OFFICER at backend; ADMIN-only identities cannot use them despite the intended hierarchy.
- Item details by ID and UUID do not apply owner checks and return broad reporter/workflow fields to any authenticated user.
- Claim evidence controller admits ADMIN, but the service permits claimant or exact OFFICER only; ADMIN-only access therefore fails in the service.
- Self-claim review is not explicitly rejected for a multi-role USER+OFFICER account.

## Enforcement rules

1. `UserType` must never be used as a substitute for role authorization.
2. Only ADMIN endpoints may assign/revoke ADMIN or OFFICER roles.
3. A reviewer must differ from the claimant.
4. Every private report/evidence read checks ownership or appropriate operational role.
5. Account status and token/session state must be checked after login and on protected requests.
6. Admin-only routes remain protected in Spring Security even when the frontend hides them.
