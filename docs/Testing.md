# Testing

## Local commands

From the repository root run `mvn test`. From frontend run `npm test` and `npm run build`. The [Postman guide](../postman/README.md) describes API checks. Use a disposable database for requests that create or modify data.

## Recorded results

| Date | Backend | Frontend | SQL Server |
|---|---|---|---|
| 2026-12-17 | 92 tests passed | 3 tests passed, build passed | Not run |
| 2026-12-19 | 123 tests passed | 18 of 23 tests passed, build passed | Not run |

The 2026-12-19 router failures involved logo asset resolution in Vitest. These are historical results, not a new test run. Unit and MVC tests do not establish SQL Server migration compatibility or concurrency behavior.

## Remaining verification

- Rehearse migrations on a restored disposable SQL Server database.
- Test competing claim approvals, handovers and authorization against that database.
- Check private evidence access and public item responses.
- Recheck frontend router tests and perform a browser smoke test.

The archived reports contain detailed commands, workarounds and earlier findings.
