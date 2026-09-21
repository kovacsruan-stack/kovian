# KOVIAN full local audit. Does not modify repositories or start services.
$ErrorActionPreference="Continue"
Set-StrictMode -Version Latest
$Root=Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSScriptRoot))
$Kovian=Join-Path $Root "kovian"
$LogDir=Join-Path $Kovian "dev\local\logs"
$Log=Join-Path $LogDir "full-audit.log"
New-Item -ItemType Directory -Force -Path $LogDir | Out-Null
$stageResults=@()

function Record([string]$message) {
  Add-Content -Path $Log -Value $message
}

function Run([string]$name,[string]$cmd,[string]$wd) {
  if(-not(Test-Path $wd)) {
    Record "FAIL missing working directory $wd"
    $script:stageResults+="FAIL | $name | missing working directory"
    return 1
  }
  Record ("=== "+$name+" ===")
  $safe=($name -replace '[^A-Za-z0-9._-]','_')
  $stdout=Join-Path $LogDir ($safe+".stdout.log")
  $stderr=Join-Path $LogDir ($safe+".stderr.log")
  Push-Location $wd
  try {
    Remove-Item $stdout,$stderr -Force -ErrorAction SilentlyContinue
    $p=Start-Process -FilePath "powershell.exe" -WorkingDirectory $wd -ArgumentList @("-NoProfile","-NonInteractive","-Command",$cmd) -RedirectStandardOutput $stdout -RedirectStandardError $stderr -Wait -PassThru
    $code=$p.ExitCode
    if(Test-Path $stdout){Get-Content $stdout -ErrorAction SilentlyContinue | ForEach-Object {Record $_}}
    if(Test-Path $stderr){
      $stderrLines=Get-Content $stderr -ErrorAction SilentlyContinue
      foreach($line in $stderrLines){Record ("STDERR | "+$line)}
    }
    if($code -eq 0) {
      $script:stageResults+="PASS | $name"
    } else {
      $script:stageResults+="FAIL | $name | exit=$code"
    }
    Record ("RESULT | $name | exit=$code")
    return $code
  } finally {
    Pop-Location
  }
}
function CheckRepositoryState([string]$repoName) {
  $path=Join-Path $Root $repoName
  $errors=0
  $branch=(git -C $path branch --show-current).Trim()
  if([string]::IsNullOrWhiteSpace($branch)) {
    Record "FAIL repository state | $repoName | detached HEAD"
    $errors++
  } else {
    Record "INFO repository state | $repoName | branch=$branch"
    if($branch -ne "feat/local-dev-orchestration") { Record "NOTICE repository branch | $repoName | expected=feat/local-dev-orchestration actual=$branch" }
  }
  $porcelain=@(git -C $path status --porcelain=v1)
  if($porcelain.Count -gt 0) {
    Record "FAIL dirty working tree | $repoName"
    $porcelain | ForEach-Object { Record ("  DIRTY | "+$_) }
    $errors++
  } else {
    Record "PASS clean working tree | $repoName"
  }
  $remoteRef="origin/feat/local-dev-orchestration"
  git -C $path rev-parse --verify $remoteRef *> $null
  if($LASTEXITCODE -eq 0) {
    $localSha=(git -C $path rev-parse HEAD).Trim()
    $remoteSha=(git -C $path rev-parse $remoteRef).Trim()
    if($localSha -ne $remoteSha) {
      $counts=(git -C $path rev-list --left-right --count "$remoteRef...HEAD").Trim()
      Record "FAIL repository drift | $repoName | remote..local=$counts | remote=$remoteSha | local=$localSha"
      $errors++
    } else {
      Record "PASS repository synchronized | $repoName | $localSha"
    }
  } else {
    Record "NOTICE repository remote ref unavailable | $repoName | $remoteRef"
  }
  return $errors
}

function CheckFlyway([string]$repoName) {
  $migrationDir=Join-Path $Root "$repoName\src\main\resources\db\migration"
  if(-not(Test-Path $migrationDir)) {
    Record "SKIP Flyway check | $repoName | migration directory absent"
    return 0
  }
  $entries=Get-ChildItem -Path $migrationDir -File -Filter "*.sql" | ForEach-Object {
    if($_.Name -match '^(V[^_]+)__') {
      [PSCustomObject]@{Version=$Matches[1];File=$_.Name}
    }
  }
  $duplicates=$entries | Group-Object Version | Where-Object { $_.Count -gt 1 }
  if($duplicates) {
    foreach($dup in $duplicates) {
      Record ("FAIL Flyway duplicate | "+$repoName+" | "+$dup.Name+" | "+(($dup.Group.File)-join ", "))
    }
    return 1
  }
  Record "PASS Flyway version uniqueness | $repoName"
  return 0
}

function CheckPowerShell([string]$repoName) {
  $count=0
  $errors=0
  $path=Join-Path $Root "$repoName\dev\local"
  if(-not(Test-Path $path)) {
    Record "SKIP PowerShell syntax | $repoName | no dev/local directory"
    return 0
  }
  foreach($file in Get-ChildItem -Path $path -Filter "*.ps1" -File) {
    $count++
    $tokens=$null
    $parseErrors=$null
    [System.Management.Automation.Language.Parser]::ParseFile($file.FullName,[ref]$tokens,[ref]$parseErrors) | Out-Null
    if($parseErrors.Count -gt 0) {
      $errors++
      Record ("FAIL PowerShell syntax | "+$file.FullName)
      $parseErrors | ForEach-Object { Record ("  "+$_.Message) }
    }
  }
  if($errors -eq 0) {
    Record "PASS PowerShell syntax | $repoName | files=$count"
  }
  return $errors
}

function CheckJson([string]$repoName,[string]$relativePath) {
  $path=Join-Path $Root "$repoName\$relativePath"
  if(-not(Test-Path $path)) {
    Record "FAIL JSON missing | $path"
    return 1
  }
  try {
    Get-Content $path -Raw | ConvertFrom-Json | Out-Null
    Record "PASS JSON | $repoName/$relativePath"
    return 0
  } catch {
    Record "FAIL JSON | $repoName/$relativePath | $($_.Exception.Message)"
    return 1
  }
}

function CheckContractStrings {
  $rules=@(
    @{Name="Fitness action catalog";Needle="fitness.get_action_catalog";Repo="kovian-fitness"},
    @{Name="Finance risk federation";Needle="finance.get_risk";Repo="kovian-finance"},
    @{Name="KOVI federation secret";Needle="KOVI_DOMAIN_FEDERATION_SECRET";Repo="kovian-fitness"}
  )
  $errors=0
  foreach($rule in $rules) {
    $repoRoot=Join-Path $Root $rule.Repo
    if(-not(Test-Path $repoRoot)) {
      Record "FAIL contract scan repo missing | $($rule.Repo)"
      $errors++
      continue
    }
    $hits=Get-ChildItem -Path $repoRoot -Recurse -File -ErrorAction SilentlyContinue |
      Where-Object { $_.FullName -notmatch "\\(.git|node_modules|target|dist|build)\\" -and $_.Extension -in @(".ts",".tsx",".java",".yml",".yaml",".json",".properties",".sql") } |
      Select-String -SimpleMatch -Pattern $rule.Needle -List -ErrorAction SilentlyContinue
    if(-not $hits) {
      Record "FAIL contract surface | $($rule.Name) | $($rule.Repo) | $($rule.Needle)"
      $errors++
    } else {
      Record "PASS contract surface | $($rule.Name) | $($rule.Repo)"
    }
  }
  return $errors
}
function CheckKoviApiScopes {
  $httpPath=Join-Path $Root "kovi-ai\src\api\http-server.ts"
  $apiPath=Join-Path $Root "kovi-ai\src\application\api\api-key-service.ts"
  $toolPaths=@(
    (Join-Path $Root "kovi-ai\src\domain\tools\tool-factory.ts"),
    (Join-Path $Root "kovi-ai\src\domain\tools\dev-tools.ts"),
    (Join-Path $Root "kovi-ai\src\domain\tools\github-tools.ts"),
    (Join-Path $Root "kovi-ai\src\domain\tools\integration-tools.ts")
  )
  foreach($p in @($httpPath,$apiPath)+$toolPaths){if(-not(Test-Path $p)){Record "FAIL KOVI API scopes | missing $p";return 1}}
  $http=Get-Content $httpPath -Raw
  $api=Get-Content $apiPath -Raw
  $used=New-Object System.Collections.Generic.HashSet[string]
  foreach($m in [regex]::Matches($http,'scopeFor\([^,]+,\s*"([^"]+)"\)')){$null=$used.Add($m.Groups[1].Value)}
  foreach($p in $toolPaths){
    $raw=Get-Content $p -Raw
    foreach($m in [regex]::Matches($raw,'requiredApiScope:"([^"]+)"')){$null=$used.Add($m.Groups[1].Value)}
  }
  $declared=New-Object System.Collections.Generic.HashSet[string]
  $scopeBlock=[regex]::Match($api,'export const KOVI_API_SCOPES\s*=\s*\[(.*?)\]\s+as const;', [System.Text.RegularExpressions.RegexOptions]::Singleline)
  if(-not $scopeBlock.Success){Record "FAIL KOVI API scopes | declaration not found";return 1}
  foreach($m in [regex]::Matches($scopeBlock.Groups[1].Value,'"([^"]+)"')){$null=$declared.Add($m.Groups[1].Value)}
  $missing=@($used | Where-Object { -not $declared.Contains($_) })
  if($missing.Count -gt 0){Record ("FAIL KOVI API scopes | missing declarations: "+($missing -join ", "));return $missing.Count}
  Record ("PASS KOVI API scopes | used="+$used.Count+" declared="+$declared.Count)
  return 0
}

function CheckFederationContracts {
  $checks=@(
    @{name="Fitness KOVI action tool";path=(Join-Path $Root "kovi-ai\src\domain\tools\tool-factory.ts");needle='"fitness.get_action_catalog"'},
    @{name="Fitness action controller";path=(Join-Path $Root "kovian-fitness\src\main\java\com\dev\quikkkk\modules\ai\controller\KoviFitnessActionCatalogController.java");needle='TOOL_NAME = "fitness.get_action_catalog"'},
    @{name="Fitness action adapter";path=(Join-Path $Root "kovi-ai\src\infrastructure\fitness\kovi-fitness-adapter.ts");needle='allowedTools:["fitness.get_action_catalog"]'},
    @{name="Finance contract v1.4";path=(Join-Path $Root "kovian-finance\src\main\java\com\kovian\finance\ai\api\KoviFinanceInternalController.java");needle='contractVersion","1.4"'},
    @{name="Finance registry contract";path=(Join-Path $Kovian "registry\contracts.yaml");needle='id: finance-domain-tool-v1.4'}
  )
  $errors=0
  foreach($c in $checks){
    if(-not(Test-Path $c.path)){Record "FAIL federation contract | $($c.name) | missing file";$errors++;continue}
    $raw=Get-Content $c.path -Raw
    if(-not $raw.Contains($c.needle)){Record "FAIL federation contract | $($c.name) | missing expected binding";$errors++}
    else{Record "PASS federation contract | $($c.name)"}
  }
  return $errors
}

function CheckKoviLocalEnv {
  $path=Join-Path $Kovian "dev\local\.env.kovi"
  $errors=0
  if(-not(Test-Path $path)) {
    Record "FAIL KOVI local env | missing dev/local/.env.kovi (copy .env.kovi.example and configure required values)"
    return 1
  }
  $raw=Get-Content $path -Raw
  foreach($name in @("SUPABASE_URL","SUPABASE_SERVICE_ROLE_KEY","KOVI_INTERNAL_API_KEY","KOVI_DOMAIN_FEDERATION_SECRET","KOVIAN_FINANCE_INTERNAL_API_KEY")) {
    if($raw -notmatch "(?m)^$name=(.+)$") {
      Record "FAIL KOVI local env | missing or blank $name"
      $errors++
    }
  }
  foreach($name in @("KOVI_INTERNAL_API_KEY","KOVI_DOMAIN_FEDERATION_SECRET","KOVIAN_FINANCE_INTERNAL_API_KEY")) {
    $m=[regex]::Match($raw,"(?m)^"+[regex]::Escape($name)+"=(.*)$")
    if($m.Success -and $m.Groups[1].Value.Length -lt 32) {
      Record "FAIL KOVI local env | $name must contain at least 32 characters"
      $errors++
    }
  }
  if($errors -eq 0){Record "PASS KOVI local env | required values present and sized correctly"}
  return $errors
}

function CheckLocalAutomation {
  $localPath=Join-Path $Kovian "dev\local"
  $errors=0
  foreach($file in Get-ChildItem -Path $localPath -File | Where-Object { $_.Extension -in @(".ps1",".vbs") }) {
    $raw=Get-Content $file.FullName -Raw
    if($raw -match "D:\\GitHub\\kovian") {
      Record "FAIL hardcoded local path | $($file.Name)"
      $errors++
    }
  }
  foreach($name in @("start-kovian-on-login-v2.ps1","start-kovian-on-login.ps1")) {
    $path=Join-Path $localPath $name
    if(Test-Path $path) {
      $raw=Get-Content $path -Raw
      $composeAt=$raw.IndexOf("@composeEnv")
      $envAt=$raw.IndexOf('$envFile = Join-Path')
      if($composeAt -ge 0 -and ($envAt -lt 0 -or $envAt -gt $composeAt)) {
        Record "FAIL startup env initialization order | $name"
        $errors++
      } else { Record "PASS startup env initialization order | $name" }
    }
  }
  foreach($name in @("start-local.ps1","sync-kovian.ps1")) {
    $path=Join-Path $localPath $name
    if(Test-Path $path) {
      $raw=Get-Content $path -Raw
      if($raw -notmatch "\$PSScriptRoot" -or $raw -notmatch "Set-StrictMode") {
        Record "FAIL local automation hardening | $name"
        $errors++
      } else { Record "PASS local automation hardening | $name" }
    }
  }
  return $errors
}

function CheckKoviDatabaseGovernance {
  $migrationDir=Join-Path $Root "kovi-ai\supabase\migrations"
  $files=Get-ChildItem -Path $migrationDir -Filter "*.sql" -File -ErrorAction SilentlyContinue
  $required=@(
    @{Needle="create or replace function kovi.consume_rate_limit";Label="consume_rate_limit"},
    @{Needle="create or replace function kovi.reserve_rate_limit_tokens";Label="reserve_rate_limit_tokens"},
    @{Needle="create or replace function kovi.reconcile_rate_limit_tokens";Label="reconcile_rate_limit_tokens"},
    @{Needle="revoke all on function kovi.consume_rate_limit";Label="rate-limit revoke"},
    @{Needle="grant execute on function kovi.consume_rate_limit";Label="rate-limit grant"}
  )
  $errors=0
  $all=($files | ForEach-Object {Get-Content $_.FullName -Raw}) -join [Environment]::NewLine
  foreach($rule in $required){
    if($all -notmatch [regex]::Escape($rule.Needle)){Record "FAIL KOVI database governance | missing $($rule.Label)";$errors++}
    else{Record "PASS KOVI database governance | $($rule.Label)"}
  }
  return $errors
}

function CheckSupabaseSecurity {
  $dir=Join-Path $Root "kovi-ai\supabase\migrations"
  if(-not(Test-Path $dir)){Record "SKIP Supabase security audit | migrations absent";return 0}
  $errors=0
  foreach($file in Get-ChildItem -Path $dir -Filter "*.sql" -File) {
    $raw=Get-Content $file.FullName -Raw
    if($raw -match "(?i)security definer") {
      if($raw -notmatch "(?i)revoke all on function") {
        Record "FAIL Supabase security definer without revoke | $($file.Name)"
        $errors++
      } else { Record "PASS Supabase security definer grants | $($file.Name)" }
      if($raw -notmatch "(?i)set search_path") {
        Record "FAIL Supabase security definer without explicit search_path | $($file.Name)"
        $errors++
      }
    }
  }
  return $errors
}

function CheckYaml([string]$repoName) {
  $workflows=Join-Path $Root "$repoName\.github\workflows"
  if(-not(Test-Path $workflows)) {
    Record "SKIP workflow YAML syntax | $repoName"
    return 0
  }
  if(-not(Get-Command ruby -ErrorAction SilentlyContinue)) {
    Record "SKIP workflow YAML syntax | $repoName | Ruby not installed"
    return 0
  }
  $cmd="ruby -e 'require ""yaml""; Dir["".github/workflows/*.yml"","".github/workflows/*.yaml""].flatten.each { |p| YAML.load_file(p, aliases: true) }'"
  return (Run ("Workflow YAML syntax | "+$repoName) $cmd (Join-Path $Root $repoName))
}

Record ("KOVIAN FULL AUDIT "+(Get-Date -Format o))
$failed=0

foreach($p in @("kovian","kovi-ai","kovian-fitness","kovian-finance")) {
  $path=Join-Path $Root $p
  if(-not(Test-Path (Join-Path $path ".git"))) {
    Record "MISSING REPO $p"
    $failed++
    continue
  }
  $b=(git -C $path branch --show-current).Trim()
  Record "$p branch=$b"
  $state=CheckRepositoryState $p
  if($state -ne 0){$failed+=$state}
  git -C $path diff --check
  if($LASTEXITCODE -ne 0) {
    Record "FAIL $p git diff --check"
    $failed++
  } else {
    Record "PASS $p git diff --check"
  }
}

$failed += CheckFlyway "kovian-fitness"
$failed += CheckFlyway "kovian-finance"
$failed += CheckJson "kovi-ai" "package.json"
$failed += CheckJson "kovi-ai" "tsconfig.json"
$failed += CheckJson "kovian-fitness" "frontend\package.json"
$failed += CheckJson "kovian-finance" "frontend\package.json"
$failed += CheckContractStrings
$failed += CheckSupabaseSecurity
$failed += CheckKoviDatabaseGovernance
$failed += CheckPowerShell "kovian"
$failed += CheckLocalAutomation
$failed += CheckKoviLocalEnv
$failed += CheckKoviApiScopes
$failed += CheckFederationContracts
$failed += CheckYaml "kovian"
$failed += CheckYaml "kovi-ai"
$failed += CheckYaml "kovian-fitness"
$failed += CheckYaml "kovian-finance"

if(-not(Get-Command docker -ErrorAction SilentlyContinue)) {
  Record "FAIL docker command missing"
  $failed++
} else {
  docker info *> $null
  if($LASTEXITCODE -ne 0) {
    Record "FAIL Docker Engine"
    $failed++
  } else {
    Record "PASS Docker Engine"
  }
}

$composeBase=Join-Path $Kovian "dev\local\docker-compose.local.yml"
$composeOverride=Join-Path $Kovian "dev\local\docker-compose.local.paths.yml"
$koviEnv=Join-Path $Kovian "dev\local\.env.kovi"
$koviEnvExample=Join-Path $Kovian "dev\local\.env.kovi.example"
if((Test-Path $koviEnvExample) -and -not(Test-Path $koviEnv)) { Record "FAIL local .env.kovi absent; KOVI AI compose profile cannot be considered configured." }
$composeEnv=@()
if(Test-Path $koviEnv){$composeEnv=@("--env-file",$koviEnv)}
if((Test-Path $composeBase) -and (Test-Path $composeOverride)) {
  docker compose @composeEnv -f $composeBase -f $composeOverride config --quiet
  if($LASTEXITCODE -ne 0) {
    Record "FAIL unified compose config"
    $failed++
  } else {
    Record "PASS unified compose config"
  }
} else {
  Record "FAIL unified compose files missing"
  $failed++
}

$r=Run "Fitness Maven verify" ".\mvnw.cmd -B -ntp clean verify" (Join-Path $Root "kovian-fitness");if($r-ne 0){$failed++}
$r=Run "Fitness frontend build and lint" "npm ci; if($LASTEXITCODE -eq 0){npm run build}; if($LASTEXITCODE -eq 0){npm run lint}" (Join-Path $Root "kovian-fitness\frontend");if($r-ne 0){$failed++}
$r=Run "Fitness Docker build" "docker compose -f $composeBase -f $composeOverride build fitness-api" $Kovian;if($r-ne 0){$failed++}

$r=Run "Finance Maven verify" "mvn -B -ntp clean verify" (Join-Path $Root "kovian-finance");if($r-ne 0){$failed++}
$r=Run "Finance Docker build" "docker compose -f $composeBase -f $composeOverride build finance-api" $Kovian;if($r-ne 0){$failed++}
$r=Run "Finance frontend build and lint" "npm install --package-lock=false; if($LASTEXITCODE -eq 0){npm run build}; if($LASTEXITCODE -eq 0){npm run lint --if-present}" (Join-Path $Root "kovian-finance\frontend");if($r-ne 0){$failed++}

$r=Run "KOVI AI check" "npm install --package-lock=false; if($LASTEXITCODE -eq 0){npm run typecheck}; if($LASTEXITCODE -eq 0){npm run lint}; if($LASTEXITCODE -eq 0){npm run test}; if($LASTEXITCODE -eq 0){npm run verify:pwa}; if($LASTEXITCODE -eq 0){npm run build}" (Join-Path $Root "kovi-ai");if($r-ne 0){$failed++}
$r=Run "KOVI AI Docker build" "docker compose -f $composeBase -f $composeOverride --profile ai build kovi-ai" $Kovian;if($r-ne 0){$failed++}

try {
  & docker compose @composeEnv -f $composeBase -f $composeOverride config --quiet 2>&1 | Tee-Object -FilePath $Log -Append
  if($LASTEXITCODE -ne 0){$failed++}
} catch {
  Record ("FAIL final compose validation | "+$_.Exception.Message)
  $failed++
}

Record "=== AUDIT SUMMARY ==="
$stageResults | ForEach-Object { Record $_ }
Record "RESULT failures=$failed"
Record "Audit completed at $(Get-Date -Format o)"
if($failed-ne 0){exit 1}else{exit 0}
