Set-StrictMode -Version Latest
$compose = Join-Path $PSScriptRoot 'docker-compose.local.yml'
$override = Join-Path $PSScriptRoot 'docker-compose.local.paths.yml'
& docker compose -f $compose -f $override down --remove-orphans