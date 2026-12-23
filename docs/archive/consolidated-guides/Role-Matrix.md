# Roles and Permissions

CampusFind distinguishes a person's campus affiliation from their application permissions.

| Field | Values | Meaning |
|---|---|---|
| User type | STUDENT, STAFF, GUEST, EXTERNAL | Describes affiliation; does not grant admin or officer access. |
| System role | USER, OFFICER, ADMIN | Controls protected application actions. Registration assigns USER. |

## Main responsibilities

| Role | Main responsibilities |
|---|---|
| USER | Report lost or found items, browse public items, submit and track claims, use conversations they belong to, and manage their own profile. |
| OFFICER | Review found reports and claims, verify ownership evidence, record receipt and physical handover, and create case-linked conversations with a claimant or finder. |
| ADMIN | Manage accounts and roles, categories and locations, and audit records. |

The backend is the authorization authority. Hidden Vue buttons and route guards are not security controls. For an endpoint's exact roles, consult the [API reference](../../api/API-Reference.md) and the controller/security configuration. Do not infer permissions from user type or assume that ADMIN automatically has every OFFICER permission.
