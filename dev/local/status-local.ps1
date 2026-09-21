Set-StrictMode -Version Latest
$compose = Join-Path $PSScriptRoot 'docker-compose.local.yml'
$override = Join-Path $PSScriptRoot 'docker-compose.local.paths.yml'
& docker compose -f $compose -f $override ps --format table
Write-Host ''
Write-Host 'Fitness API: http://localhost:8081/actuator/health'
Write-Host 'Finance API: http://localhost:8082/actuator/health'
Write-Host 'KOVI AI:     http://localhost:3003/health'
Write-Host "Health:" -ForegroundColor Cyan
$urls=@("http://localhost:8081/actuator/health","http://localhost:8082/actuator/health","http://localhost:3003/health")
foreach($url in $urls){try{$r=Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 3;Write-Host "$url -> $($r.StatusCode)"}catch{Write-Host "$url -> unavailable" -ForegroundColor Yellow}}
