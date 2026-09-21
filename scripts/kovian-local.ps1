$ErrorActionPreference = "Stop"
if (-not $env:KOVIAN_WORKSPACE_ROOT) { $env:KOVIAN_WORKSPACE_ROOT = "D:\GitHub" }
node "$PSScriptRoot\kovian-local.mjs" @args
exit $LASTEXITCODE
