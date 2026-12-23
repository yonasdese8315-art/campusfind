# CampusFind Postman checks

These request files extend the existing `CampusFind Local` resources and use its existing `{{baseUrl}}` variable. Add the following values to a local Postman environment; never commit real tokens or credentials:

- `userToken`
- `officerToken`
- `adminToken`
- `categoryId` (only for the guarded report-creation request)
- `allowWrites` (`true` only against a disposable database)

Requests with role tokens skip themselves when the expected environment token is missing. The item creation request also skips unless `allowWrites=true` and `categoryId` is set. The write request creates a persistent LOST report; clean it up after using an isolated database.

The existing collection remains in place. Current checks cover a portion of the read and authorization paths (200, 201, 401, and 403). They do not yet cover every endpoint or 400/404/409/500 behavior. Run collection mutations only against a disposable database; no live Postman requests were executed during this audit.
