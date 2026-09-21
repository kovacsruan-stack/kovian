# KOVIAN full local audit. Does not modify repositories or start services.
$ErrorActionPreference="Continue"
Set-StrictMode -Version Latest
$Root="D:\GitHub"
$Kovian=Join-Path $Root "kovian"
$LogDir=Join-Path $Kovian "dev\local\logs"
$Log=Join-Path $LogDir "full-audit.log"
New-Item -ItemType Directory -Force -Path $LogDir|Out-Null
$stageResults=@()
function Run($name,$cmd,$wd){
  if(-not(Test-Path $wd)){Add-Content $Log "FAIL missing working directory $wd";$script:stageResults+="FAIL | $name | missing working directory";return 1}
  Add-Content $Log ("=== "+$name+" ===")
  Push-Location $wd
  $temp=[System.IO.Path]::GetTempFileName()
  try {
    & powershell.exe -NoProfile -NonInteractive -Command $cmd *> $temp
    $code=$LASTEXITCODE
    Get-Content $temp | Add-Content $Log
    if($code -eq 0){$script:stageResults+="PASS | $name"}else{$script:stageResults+="FAIL | $name | exit=$code"}
    Add-Content $Log ("RESULT | $name | exit=$code")
    return $code
  } finally {
    if(Test-Path $temp){Remove-Item $temp -Force -ErrorAction SilentlyContinue}
    Pop-Location
  }
}
Add-Content $Log ("KOVIAN FULL AUDIT "+(Get-Date -Format o))
$failed=0
foreach($p in @("kovian","kovi-ai","kovian-fitness","kovian-finance")){
 $path=Join-Path $Root $p
 if(-not(Test-Path (Join-Path $path ".git"))){Add-Content $Log "MISSING REPO $p";$failed++;continue}
 $b=(git -C $path branch --show-current).Trim()
 Add-Content $Log "$p branch=$b"
 git -C $path diff --check
 if($LASTEXITCODE -ne 0){Add-Content $Log "FAIL $p git diff --check";$failed++}else{Add-Content $Log "OK $p git diff --check"}
}
if(-not(Get-Command docker -ErrorAction SilentlyContinue)){Add-Content $Log "FAIL docker command missing";$failed++}
else{docker info *> $null;if($LASTEXITCODE-ne 0){Add-Content $Log "FAIL Docker Engine";$failed++}else{Add-Content $Log "OK Docker Engine"}}
if(Test-Path "$Kovian\dev\local\docker-compose.local.paths.yml"){
 docker compose -f "$Kovian\dev\local\docker-compose.local.yml" -f "$Kovian\dev\local\docker-compose.local.paths.yml" config --quiet
 if($LASTEXITCODE-ne 0){Add-Content $Log "FAIL compose config";$failed++}else{Add-Content $Log "OK compose config"}
}else{Add-Content $Log "FAIL compose override missing";$failed++}

$r=Run "Fitness Maven verify" ".\mvnw.cmd -B clean verify" (Join-Path $Root "kovian-fitness");if($r-ne 0){$failed++}
$r=Run "Fitness frontend build" "npm ci; if($LASTEXITCODE -eq 0){npm run build}; if($LASTEXITCODE -eq 0){npm run lint}" (Join-Path $Root "kovian-fitness\frontend");if($r-ne 0){$failed++}
$r=Run "Finance Maven verify" "mvn -B clean verify" (Join-Path $Root "kovian-finance");if($r-ne 0){$failed++}
$r=Run "Finance Docker build" "docker compose -f ..\kovian\dev\local\docker-compose.local.yml -f ..\kovian\dev\local\docker-compose.local.paths.yml build finance-api" $Kovian;if($r-ne 0){$failed++}
$r=Run "Finance frontend build" "npm install --package-lock=false; if($LASTEXITCODE -eq 0){npm run build}" (Join-Path $Root "kovian-finance\frontend");if($r-ne 0){$failed++}
$r=Run "KOVI AI check" "npm install --package-lock=false; if($LASTEXITCODE -eq 0){npm run check}; if($LASTEXITCODE -eq 0){npm run build}" (Join-Path $Root "kovi-ai");if($r-ne 0){$failed++}
$r=Run "KOVI AI Docker build" "docker compose -f ..\kovian\\dev\\local\\docker-compose.local.yml -f ..\kovian\\dev\\local\\docker-compose.local.paths.yml --profile ai build kovi-ai" $Kovian;if($r-ne 0){$failed++}
try {
  & docker compose -f "$Kovian\dev\local\docker-compose.local.yml" -f "$Kovian\dev\local\docker-compose.local.paths.yml" config --quiet 2>&1 | Tee-Object -FilePath $Log -Append
  if($LASTEXITCODE -ne 0){$failed++}
} catch { $failed++ }
Add-Content $Log "=== AUDIT SUMMARY ==="
$stageResults | ForEach-Object { Add-Content $Log $_ }
Add-Content $Log "RESULT failures=$failed"
Add-Content $Log "Audit completed at $(Get-Date -Format o)"
if($failed-ne 0){exit 1}else{exit 0}
