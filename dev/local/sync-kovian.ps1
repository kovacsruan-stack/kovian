# KOVIAN local synchronizer + selective Docker updater
# Safe-by-default: only fast-forwards clean repositories. Never reset, merge or rebase.
# Docker services are updated only after a successful Git fast-forward.

$ErrorActionPreference = "Continue"
$Mutex = New-Object System.Threading.Mutex($false, "Local\KOVIAN-Git-Sync")
$LockAcquired = $false
$DockerUpdateFailed = $false
try {
  $LockAcquired = $Mutex.WaitOne(0)
  if (-not $LockAcquired) { exit 0 }
} catch { exit 1 }
$Root = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSScriptRoot))
$Repos = @("kovian","kovi-ai","kovian-fitness","kovian-finance")
$Compose = Join-Path $Root "kovian\dev\local\docker-compose.local.yml"
$ComposeOverride = Join-Path $Root "kovian\dev\local\docker-compose.local.paths.yml"
$LogDir = Join-Path $Root "kovian\dev\local\logs"
$LogFile = Join-Path $LogDir "sync.log"
$KoviEnv = Join-Path $Root "kovian\dev\local\.env.kovi"
$ComposeEnv = @()
if (Test-Path $KoviEnv) { $ComposeEnv = @("--env-file",$KoviEnv) }
New-Item -ItemType Directory -Force -Path $LogDir | Out-Null

function Has-UsableKoviEnv {
  if (-not (Test-Path $KoviEnv)) { return $false }
  $raw = Get-Content -Path $KoviEnv -Raw
  return ($raw -match "(?m)^SUPABASE_URL\s*=\s*https?://\S+") -and ($raw -match "(?m)^SUPABASE_SERVICE_ROLE_KEY\s*=\s*\S+")
}

function Log($Message) {
  Add-Content -Path $LogFile -Value "$(Get-Date -Format 'yyyy-MM-dd HH:mm:ss') | $Message"
}

function Docker-Update([string[]]$Services) {
  if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    Log "DOCKER | unavailable; skipped update for $($Services -join ',')"
    return
  }
  if (-not (Test-Path $Compose)) {
    Log "DOCKER | compose file not found: $Compose"
    Set-Variable -Name DockerUpdateFailed -Value $true -Scope 1
    return $false
  }
  if (-not (Test-Path $ComposeOverride)) {
    Log "DOCKER | compose override not found: $ComposeOverride"
    Set-Variable -Name DockerUpdateFailed -Value $true -Scope 1
    return $false
  }

  $unique = @($Services | Select-Object -Unique)
  if ($unique -contains "kovi-ai" -and -not (Has-UsableKoviEnv)) {
    Log "DOCKER | KOVI AI skipped; valid dev/local/.env.kovi with Supabase credentials is not configured"
    $unique = @($unique | Where-Object { $_ -ne "kovi-ai" })
  }
  if ($unique.Count -eq 0) { return $true }

  Log "DOCKER | updating: $($unique -join ', ')"
  $files = @("-f",$Compose,"-f",$ComposeOverride)
  Push-Location (Split-Path $Compose)
  try {
    & docker compose @ComposeEnv @files up -d --build @unique 2>&1 | ForEach-Object { Log "DOCKER | $_" }
    if ($LASTEXITCODE -ne 0) {
      Log "DOCKER | FAILED | exit=$LASTEXITCODE | services=$($unique -join ',')"
      Set-Variable -Name DockerUpdateFailed -Value $true -Scope 1
      return $false
    }
    Log "DOCKER | UPDATED | services=$($unique -join ', ')"
    return $true
  } catch {
    Log "DOCKER | ERROR | $($_.Exception.Message)"
    Set-Variable -Name DockerUpdateFailed -Value $true -Scope 1
    return $false
  } finally {
    Pop-Location
  }
}

function Health-Check {
  $checks = @(
    @{Name="Fitness API"; Url="http://localhost:8081/actuator/health"},
    @{Name="Finance API"; Url="http://localhost:8082/actuator/health"}
  )
  $allHealthy = $true
  for ($attempt = 1; $attempt -le 6; $attempt++) {
    $allHealthy = $true
    foreach ($c in $checks) {
      try {
        $r = Invoke-WebRequest -Uri $c.Url -UseBasicParsing -TimeoutSec 10
        if ($r.StatusCode -lt 200 -or $r.StatusCode -ge 300) { $allHealthy = $false; Log "HEALTH | $($c.Name) | HTTP $($r.StatusCode)" }
        else { Log "HEALTH | $($c.Name) | HTTP $($r.StatusCode)" }
      } catch {
        $allHealthy = $false
        Log "HEALTH | $($c.Name) | NOT READY | $($_.Exception.Message)"
      }
    }
    if (Has-UsableKoviEnv) {
      try {
        $r = Invoke-WebRequest -Uri "http://localhost:3003/health" -UseBasicParsing -TimeoutSec 10
        if ($r.StatusCode -lt 200 -or $r.StatusCode -ge 300) { $allHealthy = $false; Log "HEALTH | KOVI AI | HTTP $($r.StatusCode)" } else { Log "HEALTH | KOVI AI | HTTP $($r.StatusCode)" }
      } catch {
        $allHealthy = $false
        Log "HEALTH | KOVI AI | not running or not ready"
      }
    } else {
      Log "HEALTH | KOVI AI | skipped; local Supabase configuration absent"
    }
    if ($allHealthy) { return $true }
    Start-Sleep -Seconds 5
  }
  return $false
}

foreach ($RepoName in $Repos) {
  $Repo = Join-Path $Root $RepoName
  if (-not (Test-Path (Join-Path $Repo ".git"))) { Log "SKIP | $RepoName | repository not found"; continue }

  Push-Location $Repo
  try {
    $branch = (git branch --show-current).Trim()
    if (-not $branch) { Log "SKIP | $RepoName | detached HEAD"; continue }

    $allowedBranches = @("feat/local-dev-orchestration", "main", "master")
    if ($allowedBranches -notcontains $branch) {
      Log "SKIP | $RepoName | branch not approved: $branch"
      continue
    }

    if (git status --porcelain) {
      Log "SKIP | $RepoName | local changes detected on $branch"
      continue
    }

    $fetchOutput = git fetch origin --prune 2>&1
    if ($LASTEXITCODE -ne 0) {
      Log "ERROR | $RepoName | git fetch failed | $($fetchOutput -join ' ')"
      continue
    }

    $remoteRef = "origin/$branch"
    git rev-parse --verify $remoteRef 2>$null | Out-Null
    if ($LASTEXITCODE -ne 0) { Log "SKIP | $RepoName | no $remoteRef"; continue }

    $local = (git rev-parse HEAD).Trim()
    $remote = (git rev-parse $remoteRef).Trim()
    if ($local -eq $remote) {
      Log "OK | $RepoName | up to date | $branch"
      continue
    }

    $behind = [int](git rev-list --count "$local..$remote")
    $ahead = [int](git rev-list --count "$remote..$local")
    if ($ahead -gt 0 -and $behind -gt 0) {
      Log "BLOCKED | $RepoName | branches diverged | ahead=$ahead behind=$behind"
      continue
    }
    if ($ahead -gt 0) {
      Log "BLOCKED | $RepoName | local branch ahead by $ahead commit(s)"
      continue
    }

    $changedFiles = @(git diff --name-only "$local..$remote")
    $pullOutput = git pull --ff-only origin $branch 2>&1
    if ($LASTEXITCODE -ne 0) {
      Log "ERROR | $RepoName | git pull failed | $($pullOutput -join ' ')"
      continue
    }

    $pullOutput | ForEach-Object { Log "$RepoName | $_" }
    Log "UPDATED | $RepoName | fast-forwarded by $behind commit(s)"

    switch ($RepoName) {
      "kovian-fitness" {
        $apiChanged = $changedFiles | Where-Object { $_ -match '^(src/|pom.xml|mvnw|mvnw.cmd|Dockerfile|docker/)' }
        $webChanged = $changedFiles | Where-Object { $_ -match '^frontend/' }
        if ($apiChanged) { Docker-Update @("fitness-api") }
        if ($webChanged) { Docker-Update @("fitness-web") }
      }
      "kovian-finance" {
        $apiChanged = $changedFiles | Where-Object { $_ -match '^(src/|pom.xml|mvnw|mvnw.cmd|Dockerfile|docker/)' }
        $webChanged = $changedFiles | Where-Object { $_ -match '^frontend/' }
        if ($apiChanged) { Docker-Update @("finance-api") }
        if ($webChanged) { Docker-Update @("finance-web") }
      }
      "kovi-ai" {
        Docker-Update @("kovi-ai")
      }
      "kovian" {
        $composeChanged = $changedFiles | Where-Object { $_ -match '^dev/local/' }
        if ($composeChanged) {
          Docker-Update @("fitness-api","fitness-web","finance-api","finance-web")
        } else {
          Docker-Update @("kovi-ai")
        }
      }
    }
  } catch {
    Log "ERROR | $RepoName | $($_.Exception.Message)"
  } finally {
    Pop-Location
  }
}

$healthOk = Health-Check
if ($DockerUpdateFailed -or -not $healthOk) {
  Log "DONE | synchronization completed with failures | dockerFailed=$DockerUpdateFailed healthOk=$healthOk"
  if ($LockAcquired) { try { $Mutex.ReleaseMutex() } catch {} }
  $Mutex.Dispose()
  exit 1
}
Log "DONE | synchronization + selective Docker update cycle completed"
if ($LockAcquired) { try { $Mutex.ReleaseMutex() } catch {} }
$Mutex.Dispose()
