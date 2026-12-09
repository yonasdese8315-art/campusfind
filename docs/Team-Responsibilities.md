# Team Responsibilities & Package Ownership

The backend uses a package-by-feature layout under `src/main/java/com/campusfind/`:

| Member | Area | Main Packages / Modules |
|---|---|---|
| Member 1 — Yonas Dessie | Backend: User Management, Authentication, Security & Audit Logs | `user/`, `auth/`, `security/`, `audit/`, `config/`, `common/` |
| Member 2 — Biruk Endegena | Frontend: User Interface | `frontend/` |
| Member 3 — Addisu Aschale | Backend: Item Management, Categories, Locations, Images, History & Matching | `item/`, `category/`, `location/`, `image/`, `history/`, `matching/` |
| Member 4 — Amanuel Assefa | Frontend: User Interface | `frontend/` |
| Member 5 — Eyob Assefa | Backend: Claims, Handovers & Notifications | `claim/`, `handover/`, `notification/` |

> **Coordination Rule:** Backend members share the `User`, `Role`, and `AuditLog` components owned by Member 1 instead of creating duplicate user entities.
