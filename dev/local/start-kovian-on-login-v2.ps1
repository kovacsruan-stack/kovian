# Starts the KOVIAN local ecosystem after Docker Desktop is ready.
$ErrorActionPreference = "Continue"
$Compose = Join-Path $PSScriptRoot "docker-compose.local.yml"
$Override = Join-Path $PSScriptRoot "docker-compose.local.paths.yml"
$LogDir = Join-Path $PSScriptRoot "logs"
$LogFile = Join-Path $LogDir "startup.log"
$envFile = Join-Path $PSScriptRoot ".env.kovi"
New-Item -ItemType Directory -Force -Path $LogDir | Out-Null
function Log($m){Add-Content $LogFile "$(Get-Date -Format 'yyyy-MM-dd HH:mm:ss') | $m"}
function Has-UsableKoviEnv {
  if(-not (Test-Path $envFile)){return $false}
  $raw=Get-Content -Path $envFile -Raw
  return ($raw -match "(?m)^SUPABASE_URL\s*=\s*https?://\S+") -and ($raw -match "(?m)^SUPABASE_SERVICE_ROLE_KEY\s*=\s*\S+")
}
for($i=0;$i -lt 60;$i++){ docker info *> $null; if($LASTEXITCODE -eq 0){break}; Start-Sleep -Seconds 5 }
docker info *> $null
if($LASTEXITCODE -ne 0){Log "ERROR | Docker Engine not ready"; exit 1}
Log "Docker Engine ready"
$files = @("-f",$Compose,"-f",$Override)
$composeEnv=@()
if(Test-Path $envFile){$composeEnv=@("--env-file",$envFile)}
& docker compose @composeEnv @files up -d fitness-db fitness-redis fitness-mail fitness-api fitness-web finance-db finance-redis finance-api finance-web 2>&1 | ForEach-Object { Log $_ }
if($LASTEXITCODE -ne 0){
  Log "WARN | base ecosystem startup without rebuild failed; retrying with build"
  & docker compose @composeEnv @files up -d --build fitness-db fitness-redis fitness-mail fitness-api fitness-web finance-db finance-redis finance-api finance-web 2>&1 | ForEach-Object { Log $_ }
}
if($LASTEXITCODE -ne 0){Log "ERROR | base ecosystem startup failed"; exit 1}
if(Has-UsableKoviEnv){
  & docker compose @composeEnv @files --profile ai up -d kovi-ai 2>&1 | ForEach-Object { Log $_ }
  if($LASTEXITCODE -ne 0){
    Log "WARN | KOVI AI startup without rebuild failed; retrying with build"
    & docker compose @composeEnv @files --profile ai up -d --build kovi-ai 2>&1 | ForEach-Object { Log $_ }
  }
  if($LASTEXITCODE -ne 0){Log "ERROR | KOVI AI startup failed"; exit 1}
} else { Log "KOVI AI skipped | valid .env.kovi Supabase configuration is absent" }
Log "DONE | KOVIAN ecosystem startup completed"
