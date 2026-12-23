# CampusFind Prioritized Improvement Plan

This plan follows the read-only audit completed on 2026-12-16. Its implementation statuses and test results describe the project as reviewed on 2026-12-17; recheck the current code before treating them as present-day status. No SQL scripts were executed during that audit or the 2026-12-19 documentation cleanup.

## P0 — security and data safety

1. **Done:** Require a 32-byte-minimum `JWT_SECRET`; remove the repository fallback.
2. **Done:** Use stateless bearer authentication; reload the user from the database on every request; persist logout revocations; disable credentialed CORS.
3. **Done:** Keep profile updates away from role/account-status fields; prevent demoting/deactivating the final active ADMIN under a locked ADMIN role row.
4. **Done:** Check report ownership and role boundaries for item details, updates, claims, evidence, operational queues, and admin endpoints.
5. **Done:** Validate upload content signatures, cap Spring multipart sizes, use random server-side names, and keep claim evidence behind ownership/operator checks.
6. **Done:** Keep history/audit-linked reports by archiving to CLOSED; pending claims are rejected with audit entries and notifications when a report is closed.
7. **Done:** Add compatibility fixes for fresh SQL setup and a reviewed, data-preserving legacy reconciliation proposal. Do not run it against a live database without backup/rehearsal.

## P1 — complete core workflows

1. **Done:** Found reports have separate review and custody state. New submissions await officer review and physical receipt before they can be claimed.
2. **Done:** Officers can take unassigned claims; assignment is locked transactionally, recorded in claim history, and admin reassignment requires a reason.
3. **Done:** Assigned officers can review claims, request more information, approve or reject with a reason, and only one claim can be approved per report. Claimants can respond and add private evidence.
4. **Done:** Receipt and release are separate transactional handovers. Release requires an approved matching claim, office custody, and officer identity verification; audit and item history are recorded.
5. **Done:** Add real role-specific dashboards, operational queues, user history, and relevant notifications.
6. **Done:** Add soft activation/deactivation for categories and locations with admin audit events and active-only selection for reporting.
7. **Done:** Add private evidence list/download UI to claimant and assigned-officer claim review surfaces.
8. **Done:** Add server-side public item search pagination, fixed/safe sort options, and batch loading of location/image/claim counts for list responses.

## P2 — API, tests, and documentation

1. **Done:** Add Springdoc OpenAPI with JWT bearer support, request/response DTO generation, shared error response documentation, and routes permitted only under the `dev` Spring profile.
2. **Done:** Add Vitest service-contract tests for public pagination and private claim evidence operations.
3. **Done:** Update setup, workflow, API, database, ER, security, Swagger, and deployment documentation; preserve Postman request resources.
4. **Remaining:** Add pagination to other large operational lists (users, audit, claims, notifications, and handovers) after agreeing response contracts with the current Vue pages.
5. **Remaining:** Add SQL Server integration tests for constraints, data migrations, and concurrent workflows. Unit/mock tests cannot prove SQL Server compatibility.
6. **Remaining:** Normalize the mixture of enveloped and raw DTO/list response bodies in a versioned API change rather than silently breaking existing consumers.

## P3 — operations and later product work

- Establish Flyway/Liquibase after manually applied schemas are inventoried and baselined.
- Add login rate limiting, password recovery, and verified email/phone delivery.
- Define notification preferences and optional email delivery.
- Add duplicate-report suggestions, match feedback, officer workload, and admin statistics.
- Configure durable external image/evidence storage, retention, monitoring, and tested backup/restore operations.
- Verify the official campus directory before treating example seed locations as authoritative.

## Final verification sequence

1. Historical test results from 2026-12-17 are in [the dated test report](Test-Report-2026-12-17.md); they have not been rerun by the documentation cleanup.
2. **Completed:** `git diff --check` passed after normalizing the claim status enum line endings.
3. **Remaining:** Rehearse SQL scripts on a restored disposable SQL Server database, compare row counts and relationships, and verify no legacy records are lost.
4. **Remaining:** Run auth, role-boundary, claim, receipt, and release workflows against that isolated database.



