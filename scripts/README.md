# CampusFind helper scripts

Run helpers from the repository root unless the script says otherwise.

- `testing/` contains optional API and Google sign-in checks. Review them before running and use a disposable environment for tests that create data.
- `setup/` contains the interactive email configuration helper. It can persist credentials in Windows user environment variables.
- `legacy/` preserves older troubleshooting helpers. Review them before use. `force-restart.ps1` stops all Java processes, `restart-spring-boot.ps1` stops the process on port 8080, and `GET_LATEST_RESET_LINK.bat` references an obsolete raw-token column. `quick-fix.ps1` changes local configuration and assumes a specific path.

Use the root `START.bat` for local startup and `apply-migrations.ps1` only for reviewed database upgrades. See [Getting Started](../docs/Getting-Started.md).
