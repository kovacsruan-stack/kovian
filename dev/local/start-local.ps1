param([switch]$Build)
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
$compose = Join-Path $PSScriptRoot 'docker-compose.local.yml'
$override = Join-Path $PSScriptRoot 'docker-compose.local.paths.yml'
$envFile = Join-Path $PSScriptRoot '.env.kovi'
function Test-KoviEnv {
  if (-not (Test-Path $envFile)) { return $false }
  $raw = Get-Content -Path $envFile -Raw
  return ($raw -match "(?m)^SUPABASE_URL\s*=\s*https?://\S+") -and ($raw -match "(?m)^SUPABASE_SERVICE_ROLE_KEY\s*=\s*\S+")
}
if (-not (Get-Command docker -ErrorAction SilentlyContinue)) { throw 'Docker Desktop is required.' }
$files = @('-f',$compose,'-f',$override)
$composeEnv = @()
if (Test-Path $envFile) { $composeEnv = @('--env-file',$envFile) }
Write-Host 'Starting KOVIAN Fitness + Finance...' -ForegroundColor Cyan
& docker compose @composeEnv @files up -d fitness-db fitness-redis fitness-mail finance-db finance-redis
if ($LASTEXITCODE -ne 0) { throw 'Infrastructure startup failed.' }
& docker compose @composeEnv @files up -d fitness-api fitness-web finance-api finance-web
if ($LASTEXITCODE -ne 0) { throw 'Base ecosystem startup failed.' }
if (Test-KoviEnv) {
  Write-Host 'Starting KOVI AI...' -ForegroundColor Cyan
  if ($Build) { & docker compose @composeEnv @files --profile ai up -d --build kovi-ai } else { & docker compose @composeEnv @files --profile ai up -d kovi-ai }
  if ($LASTEXITCODE -ne 0) { throw 'KOVI AI startup failed.' }
} else { Write-Host 'KOVI AI skipped: configure dev/local/.env.kovi with valid SUPABASE_URL and SUPABASE_SERVICE_ROLE_KEY.' -ForegroundColor Yellow }
Write-Host ''
Write-Host 'KOVIAN ecosystem local:' -ForegroundColor Green
Write-Host 'Fitness      http://localhost:5173'
Write-Host 'Fitness API  http://localhost:8081/actuator/health'
Write-Host 'Finance      http://localhost:5174'
Write-Host 'Finance API  http://localhost:8082/actuator/health'
if (Test-KoviEnv) { Write-Host 'KOVI AI      http://localhost:3003' }
if ($Build) { Write-Host "Build mode enabled." -ForegroundColor Yellow } else { Write-Host "Use .\start-local.ps1 -Build after source/Dockerfile changes." -ForegroundColor DarkGray }
