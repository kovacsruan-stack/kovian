$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) { throw "Docker não foi encontrado no PATH. Instale/inicie o Docker Desktop." }
docker version | Out-Null
docker compose version | Out-Null
if ($LASTEXITCODE -ne 0) { throw "Docker Compose não está disponível. Inicie o Docker Desktop." }
$fitness = Join-Path $root "..\kovian-fitness"
$finance = Join-Path $root "..\kovian-finance"

if (-not (Test-Path (Join-Path $fitness "frontend\package.json"))) { throw "KOVIAN Fitness não encontrado em $fitness" }
if (-not (Test-Path (Join-Path $finance "pom.xml"))) { throw "KOVIAN Finance não encontrado em $finance" }

$ip = (Get-NetIPAddress -AddressFamily IPv4 -PrefixOrigin Dhcp |
  Where-Object { $_.IPAddress -notlike "127.*" -and $_.IPAddress -notlike "169.254.*" } |
  Select-Object -First 1 -ExpandProperty IPAddress)

if (-not $ip) { throw "Não foi possível descobrir o IPv4 do PC." }

$origins = "http://localhost:5173,http://127.0.0.1:5173,http://localhost:5174,http://127.0.0.1:5174,http://$($ip):5173,http://$($ip):5174"
$envFile = Join-Path $root ".env.ecosystem.local"
"KOVIAN_ALLOWED_ORIGINS=$origins" | Set-Content -Path $envFile -Encoding utf8

Write-Host "KOVIAN local: $ip"
Write-Host "Subindo KOVI AI + Fitness + Finance + frontend + infraestrutura..."
docker compose --env-file $envFile -f (Join-Path $root "docker-compose.ecosystem.yml") up -d --build

Write-Host ""
Write-Host "Acesse no celular:"
Write-Host "Fitness: http://$($ip):5173"
Write-Host "Fitness API: http://$($ip):8081"
Write-Host "Finance Web: http://$($ip):5174"
Write-Host "Finance API: http://$($ip):8082"
Write-Host "KOVI AI: http://$($ip):3003"
Write-Host ""
Write-Host "Validando healthchecks..."
& (Join-Path $PSScriptRoot "verify-ecosystem.ps1")
