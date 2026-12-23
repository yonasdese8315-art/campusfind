# CampusFind Test Report

**Run date:** 2026-12-17  
**Scope:** current working tree after role workflow implementation and compile fixes.

## Results

| Check | Result | Details |
|---|---|---|
| Backend test suite | PASS | 92 tests, 0 failures, 0 errors, 0 skipped. |
| Frontend unit tests | PASS | 2 Vitest files; 3 tests passed. |
| Frontend production build | PASS | Vite 8.4.0 transformed 167 modules and produced the production bundle. |
| Diff whitespace check | PASS | `git diff --check` passed after normalizing `ClaimStatus.java` line endings. |
| SQL Server migrations | NOT RUN | No setup or migration script was executed against a database. |
| Live API/Postman workflows | NOT RUN | No live API requests or database mutations were performed. |
| Browser smoke test | NOT RUN | No live UI workflow was exercised during this run. |

The backend suite was run with Maven offline using a temporary repository copy inside the workspace. Mockito was loaded as a Java agent for the test run because dynamic attach stalled under the local JDK 25 environment. The effective command was `mvn -o -Dmaven.repo.local=.m2-test-repo -DargLine=-javaagent:<local mockito-core-5.23.0.jar> test`. The agent setting is an execution workaround and is not a project configuration change.

Coverage includes role boundary MVC checks, claim assignment and review transitions, evidence access control, handover service behavior, category and item services/controllers, authentication, user administration, token revocation, and related services. These tests use mocks and test configuration; they do not prove SQL Server migration compatibility or database-level concurrency behavior.

## Follow-up verification

1. Rehearse migrations `10` through `13` against a restored disposable SQL Server database, then run `database/verify_setup.sql` and compare row counts, constraints, and relationships.
2. Run report, claim, approval, receipt, release, role, and authorization workflows against that isolated database.
3. Add database-backed coverage for duplicate approvals and handovers, upload size and path validation, IDOR prevention, and concurrent transitions.
