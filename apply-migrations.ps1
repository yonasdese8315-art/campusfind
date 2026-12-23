param([string]$Server = 'localhost')

# Existing local campusfind databases only. Back up before upgrading.
$ErrorActionPreference = 'Stop'
$archive = Join-Path $PSScriptRoot 'docs/archive/database'
foreach ($name in @('19_password_reset_tokens.sql', '20_login_attempts.sql', '21_password_reset_otp.sql')) {
    $path = Join-Path $archive $name
    if (-not (Test-Path -LiteralPath $path)) { throw "Missing migration $name" }
}
foreach ($name in @('19_password_reset_tokens.sql', '20_login_attempts.sql')) {
    & sqlcmd -b -S $Server -d campusfind -E -i (Join-Path $archive $name)
    if ($LASTEXITCODE -ne 0) { throw "Migration $name failed" }
}
$exists = & sqlcmd -b -S $Server -d campusfind -E -h -1 -W -Q "SET NOCOUNT ON; SELECT CASE WHEN OBJECT_ID('dbo.PASSWORD_RESET_OTP','U') IS NULL THEN 0 ELSE 1 END"
if ($LASTEXITCODE -ne 0) { throw 'Could not inspect OTP table' }
if (($exists -join '').Trim() -eq '0') {
    & sqlcmd -b -S $Server -d campusfind -E -i (Join-Path $archive '21_password_reset_otp.sql')
    if ($LASTEXITCODE -ne 0) { throw 'OTP migration failed' }
}
$hardenPath = Join-Path $archive '22_harden_otp_and_email_verification.sql'
if (-not (Test-Path -LiteralPath $hardenPath)) { throw 'Missing migration 22_harden_otp_and_email_verification.sql' }
& sqlcmd -b -S $Server -d campusfind -E -i $hardenPath
if ($LASTEXITCODE -ne 0) { throw 'OTP hardening migration failed' }
Write-Host 'Password recovery, OTP hardening, and login tracking upgrades completed.'
