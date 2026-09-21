# KOVIAN local repository synchronizer
# Safe-by-default: only fast-forwards clean working trees. Never reset, merge or rebase.

$ErrorActionPreference = "Continue"
$Root = Split-Path -Parent (Split-Path -Parent (Split-Path -Parent $PSScriptRoot))
$Repos = @("kovian","kovi-ai","kovian-fitness","kovian-finance")
$LogDir = Join-Path $Root "kovian\dev\local\logs"
$LogFile = Join-Path $LogDir "sync.log"
New-Item -ItemType Directory -Force -Path $LogDir | Out-Null

function Log($Message) {
  Add-Content -Path $LogFile -Value "$(Get-Date -Format 'yyyy-MM-dd HH:mm:ss') | $Message"
}

foreach ($RepoName in $Repos) {
  $Repo = Join-Path $Root $RepoName
  if (-not (Test-Path (Join-Path $Repo ".git"))) { Log "SKIP | $RepoName | repository not found"; continue }
  Push-Location $Repo
  try {
    $branch = (git branch --show-current).Trim()
    if (-not $branch) { Log "SKIP | $RepoName | detached HEAD"; continue }
    if (git status --porcelain) { Log "SKIP | $RepoName | local changes detected on $branch"; continue }

    git fetch origin --prune 2>&1 | Out-Null
    $remoteRef = "origin/$branch"
    if (-not (git rev-parse --verify $remoteRef 2>$null)) { Log "SKIP | $RepoName | no $remoteRef"; continue }

    $local = (git rev-parse $branch).Trim()
    $remote = (git rev-parse $remoteRef).Trim()
    if ($local -eq $remote) { Log "OK | $RepoName | up to date | $branch"; continue }

    $behind = [int](git rev-list --count "$local..$remote")
    $ahead = [int](git rev-list --count "$remote..$local")
    if ($ahead -gt 0) { Log "BLOCKED | $RepoName | local branch ahead by $ahead commit(s)"; continue }

    if ($behind -gt 0) {
      git pull --ff-only origin $branch 2>&1 | ForEach-Object { Log "$RepoName | $_" }
      Log "UPDATED | $RepoName | fast-forwarded by $behind commit(s)"
    }
  } catch {
    Log "ERROR | $RepoName | $($_.Exception.Message)"
  } finally { Pop-Location }
}
Log "DONE | synchronization cycle completed"
