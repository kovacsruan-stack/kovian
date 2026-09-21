$compose = Join-Path $PSScriptRoot 'docker-compose.local.yml'
& docker compose -f $compose down
