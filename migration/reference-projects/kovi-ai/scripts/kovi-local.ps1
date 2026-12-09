$ErrorActionPreference="Stop"
Set-Location (Join-Path $PSScriptRoot "..")
node scripts/kovi-local.mjs @args
exit $LASTEXITCODE
