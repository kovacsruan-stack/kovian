[CmdletBinding()]
param(
    [string]$TargetVersion = "1.1.0",
    [ValidateRange(0, 10000)][int]$RequiredSchemaVersion = 34,
    [ValidatePattern('^[a-zA-Z0-9][a-zA-Z0-9_.-]{0,127}$')][string]$ContainerName = $(if ($env:KOVIAN_POSTGRES_CONTAINER) { $env:KOVIAN_POSTGRES_CONTAINER } else { $detected = (& docker ps --filter "publish=5434" --format "{{.Names}}" 2>$null | Select-Object -First 1); if ($detected) { $detected } else { "kovian-desktop-postgres" } }),
    [ValidatePattern('^[a-zA-Z0-9_][a-zA-Z0-9_-]{0,62}$')][string]$Database = "kovian",
    [ValidatePattern('^[a-zA-Z0-9_][a-zA-Z0-9_-]{0,62}$')][string]$Username = "kovian",
    [string]$BackupDirectory = "artifacts/private-install/backups",
    [ValidateRange(1, 3650)][int]$RetentionDays = 30,
    [switch]$SkipBackup
)

$ErrorActionPreference = "Stop"

function Invoke-DockerText {
    param([Parameter(Mandatory = $true)][string[]]$Arguments)
    $output = & docker @Arguments 2>$null
    if ($LASTEXITCODE -ne 0) {
        throw "Docker command failed (exit $LASTEXITCODE): docker $($Arguments -join ' ')"
    }
    return ($output | Out-String).Trim()
}

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    throw "Docker CLI is required. Update safety fails closed."
}

$running = Invoke-DockerText -Arguments @("inspect", "--format", "{{.State.Running}}", $ContainerName)
if ($running -ne "true") {
    throw "PostgreSQL container '$ContainerName' is not running. No update backup was created."
}

$schemaRaw = Invoke-DockerText -Arguments @(
    "exec", $ContainerName, "psql",
    "--username=$Username",
    "--dbname=$Database",
    "--tuples-only",
    "--no-align",
    "--set=ON_ERROR_STOP=1",
    "--command", "SELECT version FROM flyway_schema_history WHERE success = true AND version IS NOT NULL ORDER BY installed_rank DESC LIMIT 1"
)
if ($schemaRaw -notmatch '^\d+$') {
    throw "Could not resolve the live Flyway schema version. Update safety fails closed."
}
$currentSchemaVersion = [int]$schemaRaw
Write-Host "[KOVIAN-UPDATE-SAFETY] Target v$TargetVersion | Live schema V$currentSchemaVersion | Required V$RequiredSchemaVersion"

if ($currentSchemaVersion -lt $RequiredSchemaVersion) {
    throw "Schema V$currentSchemaVersion is below required V$RequiredSchemaVersion. Update refused."
}

if ($SkipBackup) {
    Write-Warning "Explicit SkipBackup was supplied. Live schema compatibility passed, but no backup/restore verification was performed."
    exit 0
}

$backupScript = Join-Path $PSScriptRoot "backup-kovian-postgres.ps1"
$verifyScript = Join-Path $PSScriptRoot "verify-kovian-postgres-backup.ps1"
if (-not (Test-Path -LiteralPath $backupScript) -or -not (Test-Path -LiteralPath $verifyScript)) {
    throw "Real PostgreSQL backup/restore scripts are missing. Update safety fails closed."
}

if ([IO.Path]::IsPathRooted($BackupDirectory)) {
    $resolvedBackupDirectory = [IO.Path]::GetFullPath($BackupDirectory)
} else {
    $repositoryRoot = Split-Path -Parent $PSScriptRoot
    $resolvedBackupDirectory = [IO.Path]::GetFullPath((Join-Path $repositoryRoot $BackupDirectory))
}

$backupParameters = @{
    ContainerName = $ContainerName
    Database = $Database
    Username = $Username
    OutputDirectory = $resolvedBackupDirectory
    RetentionDays = $RetentionDays
}
$backupResult = & $backupScript @backupParameters
if (-not $backupResult.Backup -or -not $backupResult.Manifest) {
    throw "The PostgreSQL backup script did not return a complete backup manifest."
}

$verifyOutput = @(& $verifyScript -BackupPath $backupResult.Backup -ManifestPath $backupResult.Manifest)
$restoreResult = $verifyOutput | Where-Object {
    $_ -and $_.PSObject.Properties["RestoreVerified"]
} | Select-Object -Last 1

if (-not $restoreResult -or -not $restoreResult.RestoreVerified) {
    throw "The backup did not pass isolated pg_restore verification. Update refused."
}

$manifest = Get-Content -LiteralPath $backupResult.Manifest -Raw | ConvertFrom-Json
$manifest.verifiedRestore = $true
$manifest | Add-Member -NotePropertyName verifiedRestoreAtUtc -NotePropertyValue ([DateTime]::UtcNow.ToString("o")) -Force
$manifest | Add-Member -NotePropertyName verifiedRestoreFlywayVersion -NotePropertyValue $restoreResult.FlywayVersion -Force
[System.IO.File]::WriteAllText(
    $backupResult.Manifest,
    ($manifest | ConvertTo-Json -Depth 6),
    [System.Text.UTF8Encoding]::new($false)
)

[pscustomobject]@{
    Safe = $true
    TargetVersion = $TargetVersion
    CurrentSchemaVersion = $currentSchemaVersion
    RequiredSchemaVersion = $RequiredSchemaVersion
    Backup = $backupResult.Backup
    Manifest = $backupResult.Manifest
    SHA256 = $backupResult.SHA256
    RestoreVerified = $true
    RestoredFlywayVersion = $restoreResult.FlywayVersion
}