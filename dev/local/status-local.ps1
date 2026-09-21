Set-StrictMode -Version Latest
$ErrorActionPreference='Continue'
$compose = Join-Path $PSScriptRoot 'docker-compose.local.yml'
$override = Join-Path $PSScriptRoot 'docker-compose.local.paths.yml'
$envFile = Join-Path $PSScriptRoot '.env.kovi'

function Test-KoviEnv {
 if(-not (Test-Path $envFile)){return $false}
 $raw=Get-Content -Path $envFile -Raw
 return ($raw -match "(?m)^SUPABASE_URL\s*=\s*https?://\S+") -and ($raw -match "(?m)^SUPABASE_SERVICE_ROLE_KEY\s*=\s*\S+")
}

if(-not (Get-Command docker -ErrorAction SilentlyContinue)){throw 'Docker Desktop is required.'}
& docker compose -f $compose -f $override ps --format table

$checks=@(
 @{Name='Fitness API';Url='http://localhost:8081/actuator/health'},
 @{Name='Finance API';Url='http://localhost:8082/actuator/health'}
)
if(Test-KoviEnv){
 $checks += @{Name='KOVI AI';Url='http://localhost:3003/health'}
} else {
 Write-Host 'KOVI AI: SKIPPED (local Supabase configuration absent)' -ForegroundColor DarkYellow
}

$failed=0
foreach($c in $checks){
 try{
  $r=Invoke-WebRequest -Uri $c.Url -UseBasicParsing -TimeoutSec 5
  if($r.StatusCode -ge 200 -and $r.StatusCode -lt 300){
   Write-Host "$($c.Name): OK ($($r.StatusCode))" -ForegroundColor Green
  } else {
   $failed++
   Write-Host "$($c.Name): HTTP $($r.StatusCode)" -ForegroundColor Yellow
  }
 } catch {
  $failed++
  Write-Host "$($c.Name): unavailable" -ForegroundColor Yellow
 }
}
if($failed -gt 0){exit 1}else{exit 0}
