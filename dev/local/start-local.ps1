param([switch]$Build)
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
Set-StrictMode -Version Latest
$compose = Join-Path $PSScriptRoot 'docker-compose.local.yml'
$override = Join-Path $PSScriptRoot 'docker-compose.local.paths.yml'
$envFile = Join-Path $PSScriptRoot '.env.kovi'
if (-not (Get-Command docker -ErrorAction SilentlyContinue)) { throw 'Docker Desktop is required.' }
$files = @('-f',$compose,'-f',$override)
Write-Host 'Starting KOVIAN Fitness + Finance...' -ForegroundColor Cyan
& docker compose @files up -d fitness-db fitness-redis fitness-mail finance-db finance-redis
if ($LASTEXITCODE -ne 0) { throw 'Infrastructure startup failed.' }
& docker compose @files up -d fitness-api fitness-web finance-api finance-web
if ($LASTEXITCODE -ne 0) { throw 'Base ecosystem startup failed.' }
if (Test-Path $envFile) {
  Write-Host 'Starting KOVI AI...' -ForegroundColor Cyan
  if ($Build) { & docker compose @files --profile ai up -d --build kovi-ai } else { & docker compose @files --profile ai up -d kovi-ai }
  if ($LASTEXITCODE -ne 0) { throw 'KOVI AI startup failed.' }
} else { Write-Host 'KOVI AI skipped: create dev/local/.env.kovi from .env.kovi.example.' -ForegroundColor Yellow }
Write-Host ''
Write-Host 'KOVIAN ecosystem local:' -ForegroundColor Green
Write-Host 'Fitness      http://localhost:5173'
Write-Host 'Fitness API  http://localhost:8081/actuator/health'
Write-Host 'Finance      http://localhost:5174'
Write-Host 'Finance API  http://localhost:8082/actuator/health'
if (Test-Path $envFile) { Write-Host 'KOVI AI      http://localhost:3003' }
if ($Build) { Write-Host "Build mode enabled." -ForegroundColor Yellow } else { Write-Host "Use .\start-local.ps1 -Build after source/Dockerfile changes." -ForegroundColor DarkGray }
