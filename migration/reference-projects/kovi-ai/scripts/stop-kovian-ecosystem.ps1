$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $root ".env.ecosystem.local"
docker compose --env-file $envFile -f (Join-Path $root "docker-compose.ecosystem.yml") down
