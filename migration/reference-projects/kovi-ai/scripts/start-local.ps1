param(
  [switch]$Build,
  [switch]$Logs,
  [switch]$Down
)

$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')

if ($Down) {
  docker compose -f docker-compose.local.yml down
  exit $LASTEXITCODE
}

if (-not (Test-Path '.env.local')) {
  Write-Host ''
  Write-Host 'KOVI local ainda não está configurado.' -ForegroundColor Yellow
  Write-Host 'Crie .env.local a partir de .env.example e preencha pelo menos:'
  Write-Host '  SUPABASE_URL'
  Write-Host '  SUPABASE_SERVICE_ROLE_KEY'
  Write-Host '  um provedor de IA: GEMINI_API_KEY, OPENROUTER_API_KEY, GROQ_API_KEY ou KOVI_LOCAL_BASE_URL'
  Write-Host '  KOVI_GITHUB_TOKEN para habilitar o KOVI DEV sobre GitHub'
  Write-Host ''
  exit 2
}

if ($Build) {
  docker compose -f docker-compose.local.yml build --no-cache
  if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

docker compose -f docker-compose.local.yml up -d
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host ''
Write-Host 'KOVI local iniciado.' -ForegroundColor Green
Write-Host 'Web/API: http://localhost:3003/app/'
Write-Host 'Health:  http://localhost:3003/health'
Write-Host ''

if ($Logs) {
  docker compose -f docker-compose.local.yml logs -f kovi-ai
}
