# CampusFind ER Diagram Overview

The CampusFind relational schema consists of 13 tables in `dbo` (`database/02_create_tables.sql`):

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : assigned_through
    USERS ||--o{ ITEM_REPORTS : submits
    CATEGORIES ||--o{ ITEM_REPORTS : classifies
    LOCATIONS ||--o{ ITEM_REPORTS : reported_at
    ITEM_REPORTS ||--o{ ITEM_IMAGES : has
    USERS ||--o{ CLAIMS : submits
    USERS ||--o{ CLAIMS : reviews
    ITEM_REPORTS ||--o{ CLAIMS : receives
    CLAIMS ||--o| ITEM_HANDOVERS : results_in
    USERS ||--o{ ITEM_HANDOVERS : handles
    LOCATIONS ||--o{ ITEM_HANDOVERS : occurs_at
    USERS ||--o{ NOTIFICATIONS : receives
    ITEM_REPORTS ||--o{ ITEM_STATUS_HISTORY : traces
    USERS ||--o{ ITEM_STATUS_HISTORY : changes
    ITEM_REPORTS ||--o{ ITEM_MATCHES : lost_side
    ITEM_REPORTS ||--o{ ITEM_MATCHES : found_side
    USERS ||--o{ AUDIT_LOGS : performs
    USERS ||--o{ AUDIT_LOGS : target_user
    ITEM_REPORTS ||--o{ AUDIT_LOGS : concerns

```
