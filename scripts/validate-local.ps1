[CmdletBinding()]
param(
    [switch]$SkipApi,
    [switch]$SkipBrowser,
    [switch]$BuildImages,
    [string]$ReportPath = ".sentinel-backups/local-validation-report.json"
)

$ErrorActionPreference = "Continue"
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
Set-Location $repoRoot

$results = [System.Collections.Generic.List[object]]::new()
$startedAt = (Get-Date).ToUniversalTime()

function Invoke-ValidationStep {
    param(
        [Parameter(Mandatory)][string]$Name,
        [Parameter(Mandatory)][string]$Executable,
        [Parameter(Mandatory)][string[]]$Arguments,
        [switch]$Optional
    )

    $timer = [System.Diagnostics.Stopwatch]::StartNew()
    $output = @()
    $status = "passed"
    $exitCode = 0

    if (-not (Get-Command $Executable -ErrorAction SilentlyContinue)) {
        $status = if ($Optional) { "skipped" } else { "failed" }
        $exitCode = if ($Optional) { $null } else { 127 }
        $output = @("Executable not found: $Executable")
    }
    else {
        try {
            $output = @(& $Executable @Arguments 2>&1 | ForEach-Object { "$_" })
            $exitCode = $LASTEXITCODE
            if ($null -eq $exitCode) { $exitCode = 0 }
            if ($exitCode -ne 0) { $status = "failed" }
        }
        catch {
            $status = if ($Optional) { "skipped" } else { "failed" }
            $exitCode = if ($Optional) { $null } else { 1 }
            $output = @($_.Exception.Message)
        }
    }

    $timer.Stop()
    $entry = [pscustomobject]@{
        name = $Name
        status = $status
        exitCode = $exitCode
        durationSeconds = [Math]::Round($timer.Elapsed.TotalSeconds, 2)
        output = @($output | Select-Object -Last 80)
    }
    $results.Add($entry)
    $color = switch ($status) { "passed" { "Green" } "skipped" { "Yellow" } default { "Red" } }
    Write-Host ("[{0}] {1} ({2}s)" -f $status.ToUpperInvariant(), $Name, $entry.durationSeconds) -ForegroundColor $color
    if ($status -ne "passed") {
        $entry.output | ForEach-Object { Write-Host "  $_" }
    }
}

Invoke-ValidationStep -Name "Git whitespace/conflict check" -Executable "git" -Arguments @("diff", "--check")
Invoke-ValidationStep -Name "Platform contracts" -Executable "node" -Arguments @("scripts/validate-platform-contracts.mjs")
Invoke-ValidationStep -Name "Registry validation (Ruby)" -Executable "ruby" -Arguments @("scripts/validate_registry.rb") -Optional
Invoke-ValidationStep -Name "Platform foundations (Ruby)" -Executable "ruby" -Arguments @("scripts/validate_platform_foundations.rb") -Optional
Invoke-ValidationStep -Name "Release readiness (Ruby)" -Executable "ruby" -Arguments @("scripts/release_readiness.rb") -Optional
Invoke-ValidationStep -Name "Repository contract tests" -Executable "npm" -Arguments @("--prefix", "apps/web", "test")
Invoke-ValidationStep -Name "Python governance tests" -Executable "python" -Arguments @("-m", "unittest", "discover", "-s", "tests", "-p", "test_*.py")
Invoke-ValidationStep -Name "Web TypeScript and production build" -Executable "npm" -Arguments @("--prefix", "apps/web", "run", "build")
Invoke-ValidationStep -Name "Production dependency audit" -Executable "npm" -Arguments @("--prefix", "apps/web", "audit", "--omit=dev", "--audit-level=high")

if (-not $SkipBrowser) {
    Invoke-ValidationStep -Name "Production browser smoke" -Executable "npm" -Arguments @("--prefix", "apps/web", "run", "test:browser")
}
else {
    $results.Add([pscustomobject]@{ name = "Production browser smoke"; status = "skipped"; exitCode = $null; durationSeconds = 0; output = @("Skipped by -SkipBrowser") })
}

if (-not $SkipApi) {
    $mavenWrapper = Join-Path $repoRoot "apps/api/mvnw.cmd"
    if (Test-Path $mavenWrapper) {
        Invoke-ValidationStep -Name "API clean verify" -Executable $mavenWrapper -Arguments @("-B", "-ntp", "-f", "apps/api/pom.xml", "clean", "verify")
        $dbUrl = [Environment]::GetEnvironmentVariable("KOVIAN_TEST_DATABASE_URL")
        $dbUser = [Environment]::GetEnvironmentVariable("KOVIAN_TEST_DATABASE_USERNAME")
        $dbPassword = [Environment]::GetEnvironmentVariable("KOVIAN_TEST_DATABASE_PASSWORD")
        if ([string]::IsNullOrWhiteSpace($dbUrl) -or [string]::IsNullOrWhiteSpace($dbUser) -or [string]::IsNullOrWhiteSpace($dbPassword)) {
            $results.Add([pscustomobject]@{
                name = "PostgreSQL integration environment"
                status = "skipped"
                exitCode = $null
                durationSeconds = 0
                output = @("Database URL/username/password are not all configured; Maven success does not prove PostgreSQL integration tests executed.")
            })
            Write-Warning "PostgreSQL integration environment is incomplete; database-backed integration tests are not counted as verified."
        }
        else {
            $results.Add([pscustomobject]@{
                name = "PostgreSQL integration environment"
                status = "passed"
                exitCode = 0
                durationSeconds = 0
                output = @("Test database URL and credentials are configured; inspect Maven reports to confirm the integration test count.")
            })
        }
    }
    else {
        $results.Add([pscustomobject]@{ name = "API clean verify"; status = "failed"; exitCode = 127; durationSeconds = 0; output = @("Maven wrapper not found: $mavenWrapper") })
    }
}
else {
    $results.Add([pscustomobject]@{ name = "API clean verify"; status = "skipped"; exitCode = $null; durationSeconds = 0; output = @("Skipped by -SkipApi") })
}

if ($BuildImages) {
    Invoke-ValidationStep -Name "Web Docker image build" -Executable "docker" -Arguments @("build", "--tag", "kovian-web:local-validation", "apps/web")
    Invoke-ValidationStep -Name "API Docker image build" -Executable "docker" -Arguments @("build", "--tag", "kovian-api:local-validation", "apps/api")
}

$finishedAt = (Get-Date).ToUniversalTime()
$passed = @($results | Where-Object status -eq "passed").Count
$failed = @($results | Where-Object status -eq "failed").Count
$skipped = @($results | Where-Object status -eq "skipped").Count
$report = [pscustomobject]@{
    project = "KOVIAN"
    startedAtUtc = $startedAt.ToString("o")
    finishedAtUtc = $finishedAt.ToString("o")
    summary = [pscustomobject]@{ passed = $passed; failed = $failed; skipped = $skipped }
    results = @($results)
}
if ([System.IO.Path]::IsPathRooted($ReportPath)) {
    $reportFullPath = [System.IO.Path]::GetFullPath($ReportPath)
}
else {
    $reportFullPath = [System.IO.Path]::GetFullPath((Join-Path $repoRoot $ReportPath))
}

try {
    $reportDirectory = Split-Path $reportFullPath -Parent
    if ($reportDirectory) {
        New-Item -ItemType Directory -Force -Path $reportDirectory -ErrorAction Stop | Out-Null
    }
    $report | ConvertTo-Json -Depth 6 | Set-Content -Encoding utf8 -Path $reportFullPath -ErrorAction Stop
}
catch {
    Write-Error ("Failed to write validation report to '$reportFullPath': $($_.Exception.Message)")
    exit 2
}

Write-Host ""
Write-Host ("KOVIAN local validation: {0} passed, {1} failed, {2} skipped" -f $passed, $failed, $skipped)
Write-Host "Report: $reportFullPath"
if ($failed -gt 0) { exit 1 }
exit 0
 
