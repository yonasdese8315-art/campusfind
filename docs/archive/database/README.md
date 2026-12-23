# Archived database scripts

These files retain the original scripts for upgrading older installations and historical reference. New installations need only `database/00_COMPLETE_SETUP.sql`.

- 01–07 were the alternative modular installation. Do not run them after the complete setup.
- 08–14 reconcile older schemas. Review the target schema and rehearse on a restored backup first.
- 15–21 add later features to existing schemas. Apply only the missing changes in order. Migration 21 is not idempotent.
- The disabled reset helpers and the old test and verification scripts are retained for reference. Their instructions and counts may be outdated.

See the [Database Guide](../../database/Database-Guide.md) for current instructions.
