# CampusFind Complete System Audit

**Review date:** 2026-12-16  
**Scope:** README and project documentation, Maven/Vite configuration, Java source/tests, Vue pages/components/services/router/stores, Postman resources, Git configuration, and SQL scripts 00–12.  
**Audit sequence:** repository inspection and report/plan were completed read-only before source changes.  
**Data safety:** no SQL script or live mutating API/Postman request has been executed. Existing local edits and untracked files were preserved.

## Architecture and integration map

```text
Vue view/component → Axios service → Spring MVC controller → Security/JWT filter
  → feature service and transaction → Spring Data repository/JPA entity
  → SQL Server tables, indexes, constraints, and triggers
```

The code follows package-by-feature Spring modules for authentication/users/security/audit, items/images/categories/locations/matching/history, claims/evidence/handovers/notifications. Vue uses views/components, shared Axios services, Vue Router and an authentication store. SQL Server schema management is manual with `ddl-auto=none`; Postman resources are retained. The architecture is appropriate for this existing group project and has been preserved.

## Findings by priority

| Priority | File and class/method | Finding and consequence | Recommended correction | Current status |
|---|---|---|---|---|
| P0 | `src/main/java/com/campusfind/security/JwtService.java` — signing key configuration | A committed JWT key fallback made issued tokens forgeable across installations. | Require an external secret and reject undersized keys; rotate any shared key. | **Done:** `JWT_SECRET` is required; 32-byte minimum remains enforced. |
| P0 | `src/main/java/com/campusfind/config/SecurityConfig.java`; `item/controller/ItemController.java`; `item/controller/PublicItemController.java` | Broad authenticated routes and full DTOs could block public browse and expose reporter/internal fields through item reads. | Keep an explicit public catalog DTO; restrict operational list and owner/role-protect private detail reads. | **Done:** public DTO omits internal IDs, reporter, room and custom location detail; operational routes are scoped. |
| P0 | `src/main/java/com/campusfind/item/service/ItemServiceImpl.java` — `validateStatusTransition`, `deleteItem` | Illegal status transitions could strand claims; physical deletion conflicted with history, audit and notification foreign keys. | Use a legal transition table and archive reports while preserving relations. | **Done:** RETURNED requires handover; reports archive to CLOSED and pending claims are rejected with audit/notifications. |
| P0 | `database/00_COMPLETE_SETUP.sql`; `database/04_constraints_and_indexes.sql`; `database/10_reconcile_workflow_and_locations.sql` | Fresh handover schema disagreed with JPA, required a claim for receipt, and used an unfiltered unique claim index. Old claim reconciliation could copy into absent canonical columns and fail or discard legacy data. | Align the fresh schema, allow claim-less receipt, filter uniqueness, preflight legacy rows, copy canonical values, and retain legacy columns. | **Done in source; unverified on SQL Server:** scripts 00/04/10/12 are aligned and preflight legacy data; they have not been executed. |
| P1 | `src/main/java/com/campusfind/config/SecurityConfig.java`; `auth/service/AuthServiceImpl.java`; `auth/controller/AuthController.java` | Login saved a session while bearer auth was the frontend contract and CSRF was disabled; stale session authorities could outlive role/status changes. | Choose one auth model; for bearer JWT use stateless requests and re-load current user/roles. | **Done:** stateless filter chain; no session saved or cookie credentials sent; logout revokes the bearer token. CSRF remains disabled for bearer-only requests. |
| P1 | `src/main/java/com/campusfind/claim/service/ClaimServiceImpl.java` — `reviewClaim` | Approving one claimant left other pending claims open and decision races could approve multiple claimants. | Close sibling pending claims with audit/notifications and serialize decisions by report. | **Done in service:** sibling claims are rejected; report/claim rows use pessimistic locks. SQL constraint rehearsal remains unverified. |
| P1 | `src/main/java/com/campusfind/handover/service/HandoverServiceImpl.java` — `recordHandover` | Receipt, claim approval and physical release were not consistently ordered; an approval could be confused with a completed return. | Require office receipt before claim submission/release; require approved claim and verified identity before RELEASED; retain history/audit. | **Done in service/UI:** RECEIVED sets IN_OFFICE; approval sets CLAIMED; RELEASED sets RETURNED. |
| P1 | `src/main/java/com/campusfind/claim/controller/ClaimEvidenceController.java`; `frontend/src/components/claims/ClaimEvidenceList.vue` | Backend evidence access existed but claim review pages did not expose list/download, leaving officers without the evidence they need. | Add authenticated evidence-list/download UI and maintain claim-owner/operator checks. | **Done:** shared component is used in claim review and claimant views. |
| P1 | `src/main/java/com/campusfind/user/service/UserServiceImpl.java` — account status and role replacement | A privileged user could remove/deactivate another final active ADMIN. | Serialize role-count check and preserve at least one active ADMIN. | **Done in service:** lock the ADMIN role row and deny last-admin removal/deactivation. Unit tests are included in verification. |
| P1 | `frontend/src/views/CatalogManagementView.vue`; `location/service/LocationServiceImpl.java` | Backend supported location editing/deactivation but the admin catalog only created locations. | Provide admin update and activation controls; expose only active locations to reporters. | **Done:** catalog UI can edit locations and toggle active state. |
| P1 | `src/main/resources/application.properties`; `src/main/java/com/campusfind/common/file/` | File size, signature, storage and download authorization need to match across item images and private evidence. | Enforce multipart limits, verify bytes and store randomized files; permit external durable paths in deployment. | **Done with deployment setting:** 5 MB file cap, signature checks, randomized names, scoped evidence download and `APP_UPLOAD_DIR` / `CLAIM_EVIDENCE_DIR`. Identical-content deduplication is not implemented. |
| P2 | `src/main/java/com/campusfind/item/service/ItemServiceImpl.java`; `item/repository/ItemReportRepository.java` | Public search loaded all matches and response mapping performed per-item location/image/claim lookups. | Add bounded DB-side paging and batch list enrichment. | **Done for public catalog/list mapping:** `/api/public/items/page`, size 1–50, fixed sort, batched location/image/claim counts. Legacy unpaged route remains for compatibility. |
| P2 | `src/main/java/com/campusfind/user/controller/AdminUserController.java`; `audit/controller/AuditLogController.java`; claim/notification/handover controllers | Several operational collection endpoints still return unpaged lists and can grow with database size. | Add paging after agreeing a response contract with existing Vue consumers. | **Remaining:** public item pagination is complete; other large lists still need paging. |
| P2 | `pom.xml`; `src/main/java/com/campusfind/config/OpenApiConfig.java`; `SecurityConfig.java` | No interactive API documentation or JWT-aware Swagger flow existed. | Add Boot-compatible Springdoc, bearer scheme, response documentation, and development-only route access. | **Done in source:** Springdoc 2.10.2; docs disabled outside `dev`; protected controller operations are marked for bearer auth. Runtime/API generation still needs verification. |
| P2 | `frontend/package.json`; `frontend/src/services/*.test.js` | No frontend test runner or service-contract tests existed. | Add a Vite-aligned test runner and check API paths/request behavior. | **Done and verified:** Vitest 5.1.2; 2 files and 3 tests passed. |
| P2 | `README.md`, `docs/`, `CAMPUSFIND_*` documentation | Database table count, session behavior, handover state, migration effects, and API envelopes were stale or inconsistent. | Update docs to actual behavior and mark migration/runtime checks as unverified. | **Done in docs:** README, setup, API, database, ER, deployment, audit, plan and test-report files describe the current design and call out unverified checks. |
| P2 | `src/main/java/com/campusfind/item/dto/PublicItemResponse.java` | Public response copied `locationDetail` and internal IDs from operational DTO. | Return a minimized public shape with a useful building-level location. | **Done:** public item IDs/category/location DB IDs, reporter data, room and custom location detail are omitted. |
| P2 | `frontend/src/services/api.js`; auth store/router | Bearer storage in `localStorage` remains exposed to script injection; guards are client-side convenience only. | Keep backend authorization authoritative and add a strict CSP; consider a deliberate HttpOnly-cookie/CSRF migration if required. | **Remaining risk:** JWT remains in localStorage; no CSP or cookie migration was introduced. |
| P3 | Report moderation, account recovery, rate limiting, notification delivery, operations | The system lacks a separate review state for found reports, password recovery, abuse throttling, email/WebSocket delivery, and deployment monitoring. | Confirm university policy and operational requirements before adding these features. | **Future work:** the current office-receipt workflow is implemented; these product/operations features are not claimed. |

## Current workflow contract

```text
FOUND report → officer records RECEIVED → IN_OFFICE → user submits claim
  → officer approves (CLAIMED) → verifies identity → records RELEASED (RETURNED)
```

Claim approval is not physical return. A report archive retains history and rejects outstanding claims. The SQL scripts include matching enum constraints, filtered claim/handover indexes, and a trigger ensuring a linked handover claim is approved; these database guarantees still need a disposable SQL Server rehearsal.

## API and security notes

- Registration assigns USER; self-registration/profile update cannot assign roles or account status.
- ADMIN-only user/role/catalog/audit operations and OFFICER/ADMIN operational workflows are enforced in Spring Security and service ownership checks.
- Item image/evidence file signatures are checked in addition to the declared content type. Claim evidence remains private and owner/operator-scoped.
- Most endpoints use `ApiResponse<T>`, while some claim, handover and notification endpoints return raw DTO/list bodies. The Axios client handles both; a uniform envelope needs a versioned compatibility change.
- SQL Server initialization is manual. `00_COMPLETE_SETUP.sql` is for a new database; migration scripts are proposals for existing databases. No SQL was run here.
- Swagger is configured for `dev` only. Postman request collections remain the repeatable API collection.

## Verification status

See [test report](../../Testing.md) for actual command results. Unit/mock tests and frontend build do not prove live SQL Server migration compatibility or the end-to-end workflows; those require a disposable database.

