$compose = Join-Path $PSScriptRoot 'docker-compose.local.yml'
& docker compose -f $compose ps
Write-Host ''
Write-Host 'Fitness API: http://localhost:8081/actuator/health'
Write-Host 'Finance API: http://localhost:8082/actuator/health'
Write-Host 'KOVI AI:    http://localhost:3003/health'
