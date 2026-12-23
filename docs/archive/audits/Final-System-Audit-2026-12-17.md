# CampusFind Final System Audit

**Audit date:** 2026-12-17  
**Phase:** Read-only inspection completed before the corrections in this audit cycle.  
**Project state:** Existing tracked, untracked, and deleted paths were present in Git before this audit. They were preserved. No SQL script or live database was executed.

## Scope and evidence

Reviewed the backend packages and endpoint mappings; auth/JWT/security/configuration; item, claim, evidence, handover, notification, dashboard, user, category, location, image, and matching flows; Vue router, layouts, auth store/services, active and alternate views, catalog and workflow views; SQL setup and migration scripts; Swagger/Postman resources; and the requested project documentation.

The inventory contains 155 backend Java files, 17 backend test files, 70 frontend source files, and 16 SQL scripts. Static source inspection and previously recorded test runs are evidence for code-level findings only. SQL Server migrations, live API/Postman scenarios, Swagger runtime output, and browser workflows were not verified against running services.

## Executive summary

The backend already has a substantial base: Spring Security is stateless, JWTs have an expiry and persisted logout revocation, account status and database roles are reloaded for requests, password hashing uses BCrypt, CORS is allow-listed without credentials, public item responses are minimized, and claim/receipt/release workflows have service-level validation and transaction protections.

The current application is not yet a coherent end-to-end product. The active Vue router still selects older pages with fabricated dashboard data while the newer API-backed role dashboards and workflow pages are not routed. The authentication code contains three competing token-storage conventions and a named import with no export. Item-image metadata and bytes can be reached across report ownership boundaries. The requested map is absent: there are no coordinates, coordinate verification fields, Leaflet dependency, or map component. Existing location seed rows are examples marked active, not university-verified map records. The hierarchy and API documents disagree with the current controller permissions.

## Findings

### P0 — critical security or privacy

#### P0-1. Item-image metadata exposes private image URLs across report ownership

- **Files / methods:** `src/main/java/com/campusfind/image/controller/ItemImageController.java#getItemImages`, `src/main/java/com/campusfind/image/service/ItemImageServiceImpl.java#getImagesForReport` and `loadPublicImage`, `src/main/java/com/campusfind/image/dto/ItemImageResponse.java`.
- **Actual problem:** `GET /api/items/{reportId}/images` requires authentication at the filter-chain level, but does not pass the requester to the service or check report ownership/operational role. It returns a public image URL. `GET /api/public/item-images/{fileName}` serves a file based only on its filename and filesystem presence; it does not verify that the linked report is publicly visible, approved, or active.
- **Why it matters:** An authenticated user can enumerate integer report IDs, obtain image URLs, and fetch images attached to reports that are not theirs or are not public. Private or unreviewed report photos can contain identifying information.
- **Recommended solution:** Check ownership or authorized operational access before listing metadata. Before serving bytes publicly, resolve the image record and its report and require that the report satisfies the public visibility rules; otherwise require owner/assigned officer authorization. Add IDOR and visibility tests.
- **Verified:** Yes, by controller/service inspection. No live exploit test was run.
- **Fixed:** No, pending P0 correction.

### P1 — core workflow and application integration

#### P1-1. Frontend authentication uses inconsistent and partly undefined token contracts

- **Files / methods:** `frontend/src/services/api.js`, `frontend/src/services/authService.js`, `frontend/src/stores/auth.js`, `frontend/src/App.vue`, `frontend/src/router/index.js`, `frontend/src/views/Login.vue`, `frontend/src/views/Register.vue`.
- **Actual problem:** `authService.js` imports `AUTH_TOKEN_KEY`, but `api.js` does not export it. `api.js`, `App.vue`, `router/index.js`, `Login.vue`, and `Register.vue` use `authToken`; the store removes `campusfind_token`; `api.js` separately deletes `user`. App startup reads a token but does not validate or initialize auth state. Legacy registration expects a token from `/auth/register`, while the backend returns a `UserResponse` and assigns only USER; it does not issue a JWT. Legacy login errors do not explicitly clear form credentials.
- **Why it matters:** The newer auth store/service cannot be relied on as written; protected routing can disagree with application state; registration can store an undefined token and navigate to a dashboard that requires authentication; stale credentials and identity data can remain in UI state.
- **Recommended solution:** Use one exported storage key and one Axios client contract. Initialize the auth store once before protected navigation, clear token and user state together on logout, expired/revoked tokens, and failed login, and route successful registration to login unless the backend deliberately adds a token response. Clear password input after failed authentication.
- **Verified:** Yes, by imports, storage-key search, and auth response DTO/controller inspection.
- **Fixed:** No, pending P1 correction.

#### P1-2. Active routes bypass the API-backed dashboards and workflow screens

- **Files / components:** `frontend/src/router/index.js`; active `frontend/src/views/HomePage.vue`, `Dashboard.vue`, `Login.vue`, `Register.vue`; unreferenced newer pages including `HomeView.vue`, `DashboardView.vue`, `AdminDashboardView.vue`, `ClaimsManagementView.vue`, `HandoverManagementView.vue`, `CatalogManagementView.vue`, `UserManagementView.vue`, and `AuditLogsView.vue`; `frontend/src/layouts/MainLayout.vue` and `AdminLayout.vue`.
- **Actual problem:** The router imports the older page set. `/dashboard` renders `Dashboard.vue`, whose script contains a hard-coded person, counts, sample reports, and items. Role-specific and API-backed dashboard/workflow pages exist but are not imported by the router; the layouts are also not connected to nested routes. The current route guard only checks a local-storage string and has no role-aware UX. The active home page contains hard-coded recent items and a `/report` link that has no matching route.
- **Why it matters:** The already-built officer/admin workflow UI is inaccessible in the application, dashboard values are fabricated, and primary actions can lead to the wildcard redirect. This makes the delivered frontend inconsistent with backend behavior and the documented role hierarchy.
- **Recommended solution:** Wire a single route graph to the API-backed views and layouts, preserve the public catalog and authenticated user pages, add role metadata for navigation/UX, and keep Spring authorization authoritative. Remove or clearly quarantine duplicate legacy pages only after references are checked.
- **Verified:** Yes, by router imports, component references, and hard-coded view data.
- **Fixed:** No, pending P1 correction.

#### P1-3. Requested campus map and location-coordinate workflow are absent

- **Files / classes:** `src/main/java/com/campusfind/location/entity/Location.java`, `LocationRequest.java`, `LocationResponse.java`, `LocationServiceImpl.java`; `database/00_COMPLETE_SETUP.sql`, `database/02_create_tables.sql`, `database/10_reconcile_workflow_and_locations.sql`, `database/13_role_workflows_and_reference_activation.sql`; `frontend/package.json`, `frontend/src/views/CatalogManagementView.vue`, `frontend/src/components/items/ItemForm.vue`.
- **Actual problem:** Locations have campus/category/building/room/description/active fields only. No latitude, longitude, coordinate verification or source fields exist; no Leaflet dependency or map component exists. Admins cannot set or verify coordinates, and report forms only offer a dropdown.
- **Why it matters:** The requested interactive map, building markers, map selection, search, and admin coordinate review cannot work. There is no safe basis for assigning map positions to current rows.
- **Recommended solution:** Add nullable coordinates and explicit coordinate verification/source metadata with range and paired-null SQL checks. Keep unverified new locations as inactive drafts. Add a reusable Vue map component with an active-location dropdown fallback and show only verified markers. Add a data-preserving migration and tests; do not seed guessed coordinates.
- **Verified:** Yes, by source/schema/dependency search.
- **Fixed:** No, pending P1 feature work.

#### P1-4. Seeded campus locations are active but not verified campus records

- **Files / scripts:** `database/07_sample_data.sql`, `database/10_reconcile_workflow_and_locations.sql`; `frontend/src/views/CatalogManagementView.vue`.
- **Actual problem:** Generic entries such as “Academic Buildings”, “Laboratories”, and “Other Campus Locations” are inserted with `is_active = 1`. Project database documentation calls these seeds illustrative, and no coordinates or verification state exists.
- **Why it matters:** Users can select unverified or overly broad locations as if they were confirmed Poly Campus registry records; the data cannot support reliable map markers.
- **Recommended solution:** Mark new generic records as drafts/inactive until reviewed by an administrator; preserve existing report foreign keys. Add verified location data only from a university-confirmed directory or admin verification process.
- **Verified:** Yes, by SQL and admin form inspection.
- **Fixed:** No, pending schema/seed correction.

#### P1-5. User-hierarchy and API documentation contradict current authorization

- **Files:** `CAMPUSFIND_USER_HIERARCHY.md`, `CAMPUSFIND_API_DOCUMENTATION.md`, related Postman request `postman/collections/CampusFind Local/Claim Management/Admin can read pending claim queue.request.yaml`.
- **Actual problem:** The hierarchy document says ADMIN may review claims, access other claim evidence, and record handovers. The API guide similarly describes ADMIN access to the pending queue, claim decisions, and POST handovers. Current controllers require OFFICER for pending-queue/decision/physical-handover writes; an admin-only principal receives denial. The Postman request labeled “Admin can read pending claim queue” targets `/api/claims/pending`, which is OFFICER-only; an admin read endpoint exists separately at `/api/admin/claims`.
- **Why it matters:** Operators and testers can follow incorrect instructions and misdiagnose correct authorization denials as failures.
- **Recommended solution:** Reconcile the hierarchy and API docs with current controller/service behavior, correct the admin Postman request to `/api/admin/claims`, and preserve the officer-only operational boundary.
- **Verified:** Yes, by source and Postman path inspection.
- **Fixed:** No, pending documentation correction.

### P2 — usability, performance, maintainability, and integration

#### P2-1. No supplied campus photographs are present in the workspace

- **Files / assets:** `frontend/public/` currently contains the BDU logo, icons, and the stylized `bdu-campus-illustration.svg`; workspace/attachment image search found no campus photograph.
- **Actual problem:** The current illustration is a generic drawing, not a verified photograph of BDU Polytechnic Campus. No supplied reference photo could be found in the workspace or attachment files inspected.
- **Why it matters:** The UI cannot meet the real-campus-photo requirement from available assets, and the drawing must not be presented as an actual campus photograph.
- **Recommended solution:** Keep it explicitly labeled as an illustration or neutral fallback; replace it only after the university supplies or approves authentic campus photos and usage rights.
- **Verified:** Yes, by workspace and attachment inventory.
- **Fixed:** No; university-approved media is unavailable.

#### P2-2. Large administrative and operational lists are unbounded

- **Files / methods:** `src/main/java/com/campusfind/user/service/UserServiceImpl.java#getUsers`, `AdminUserController#getUsers`, plus claim, handover, and audit list services/controllers.
- **Actual problem:** User filtering begins with `userRepository.findAll()` and filters in memory. Several operational collections also return complete lists; only the public item catalog has bounded database paging.
- **Why it matters:** Response time and memory use grow with user, audit, claim, notification, and handover history.
- **Recommended solution:** Add stable database pagination and filtering to large collections after aligning page response contracts with the Vue pages.
- **Verified:** Yes, by service/repository signatures and current API documentation.
- **Fixed:** No.

#### P2-3. Runtime role seeding is enabled in the default application configuration

- **Files / classes:** `src/main/resources/application.properties`, `src/main/java/com/campusfind/config/DataInitializer.java`.
- **Actual problem:** `app.data.init.enabled=true` is set in the default properties, and the conditional initializer creates missing USER/OFFICER/ADMIN role rows at startup. The operation is idempotent and does not create an administrator, but it still mutates production reference data by default.
- **Why it matters:** Production startup has an implicit data mutation whose deployment intent is not explicit.
- **Recommended solution:** Disable initialization by default; enable it only in a development/test profile or through an explicit deployment setting.
- **Verified:** Yes, by config and initializer inspection.
- **Fixed:** No.

#### P2-4. API documentation and Postman coverage are incomplete or stale

- **Files:** `src/main/java/com/campusfind/config/OpenApiConfig.java`, controller annotations, `CAMPUSFIND_API_DOCUMENTATION.md`, `docs/API-Documentation.md`, `postman/collections/`.
- **Actual problem:** Swagger has bearer auth and common error schemas and is restricted to the dev profile, but most controllers have no endpoint-specific operation descriptions. Postman contains useful role-boundary and basic CRUD requests but not the complete report → receipt → claim → evidence → decision → release flow. One admin pending-claim request uses the wrong route for its expected role.
- **Why it matters:** Generated schemas alone do not explain operational procedures; available requests do not provide repeatable regression coverage for the workflow.
- **Recommended solution:** Add concise operation descriptions and examples, correct stale access claims, and add collection requests/assertions for each authorized workflow step without executing them against a live database.
- **Verified:** Yes, by source and resource inventory.
- **Fixed:** No.

#### P2-5. Frontend auth, route, location, and database behavior lack focused test coverage

- **Files:** `frontend/src/services/*.test.js`, `src/test/java/`, `database/verify_setup.sql`.
- **Actual problem:** Frontend has two service-contract test files (three tests); there are no router/auth lifecycle or component tests. Backend has 92 tests from the prior run, mostly service/mock/MVC tests, but no SQL Server-backed migration/integrity tests. The verification SQL exists but was not run.
- **Why it matters:** The token mismatch, route graph, map selection, image IDOR, schema/entity alignment, and database concurrency gaps are not proven by current tests.
- **Recommended solution:** Add auth/router/map/image-access tests, then run SQL verification and migration rehearsals against a disposable SQL Server database and live workflow requests against that same isolated instance.
- **Verified:** Yes, by test inventory and last recorded test report.
- **Fixed:** No.

#### P2-6. Notification delivery is stored/in-app only and may duplicate repeated actions

- **Files / classes:** `src/main/java/com/campusfind/notification/service/NotificationServiceImpl.java`, claim/item/handover services, `frontend/src/views/NotificationsView.vue`.
- **Actual problem:** Per-user notification reads and unread counts are scoped correctly, with a 50-row cap, but notification creation has no event-level deduplication or real-time delivery. The active legacy route does not use the newer notification view.
- **Why it matters:** Repeated/retried service operations can create duplicates, and updates are not pushed to the UI in real time.
- **Recommended solution:** Keep the current accurate claim of in-app delivery; make notification creation idempotent where retries are possible, wire the API-backed view, and consider push delivery only after an operational provider is chosen.
- **Verified:** Yes, by service/controller and route inspection.
- **Fixed:** No.

### P3 — future work and university/operations decisions

- **P3-1:** No login rate limiting, password recovery, email/phone verification delivery, or account notification delivery is implemented. Add only with approved providers and policy.
- **P3-2:** Evidence and image storage defaults to local disk. Define durable storage, retention, backup, and restore procedures before production.
- **P3-3:** Obtain a university-confirmed location directory, exact building coordinates, and approved campus photographs. An OpenStreetMap listing is map data, not official university verification. No exact Poly building coordinates were seeded from the audit search.
- **P3-4:** Confirm an OpenStreetMap tile-provider deployment policy and attribution before production use; Leaflet's guide says OSM tiles are suitable for development but production use must follow the tile usage policy ([Leaflet Quick Start](https://leafletjs.com/examples/quick-start/)). The Vue-Leaflet repository describes its Vue 3 wrapper as beta ([vue-leaflet](https://github.com/vue-leaflet/vue-leaflet)); assess release health before selecting it over a small lifecycle-managed Leaflet component.

## What was already working

- Backend roles distinguish `UserType` affiliation from USER/OFFICER/ADMIN authorization; registration assigns USER only.
- JWT secret length, token expiry, stateless request handling, logout revocation, current account status, password hashing, allow-listed CORS, and dev-only Swagger controls are present in source.
- Claim assignment/review, additional-information states, evidence service access checks, claim history, sibling-claim handling, physical receipt/release state transitions, audit services, and one-approved-claim SQL indexes are present in source.
- Public item DTOs are minimized and public item search has database paging. Notifications are recipient-scoped and unread counts use repository queries.
- Hibernate `ddl-auto=none` is set. SQL scripts contain schema changes and backfills; static scan found no `DROP DATABASE`, `DROP TABLE`, `TRUNCATE TABLE`, or `DELETE FROM`. Some migrations do drop/recreate constraints or indexes before altering schema; they must still be rehearsed.

## Verification status at audit time

- Backend suite: the last recorded run passed 92 tests; it is mock/MVC based and not SQL Server integration.
- Frontend suite: the last recorded run passed 3 tests in 2 files. No auth/router component tests exist.
- Frontend build: passed after the campus illustration asset correction; it did not verify live UI/API workflows.
- SQL Server schema verification and migration rehearsal: **NOT TESTED**; no SQL was executed.
- Swagger runtime, Postman workflow, and browser end-to-end scenarios: **NOT TESTED**.

The corrections and current test results are tracked separately in `docs/planning/Improvement-Plan.md` and `docs/testing/Test-Report-2026-12-17.md`.

