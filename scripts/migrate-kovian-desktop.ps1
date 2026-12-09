[CmdletBinding(SupportsShouldProcess = $true, ConfirmImpact = 'High')]
param(
    [Parameter(Mandatory = $true)][ValidateSet('INITIALIZE_EMPTY','UPGRADE_EXISTING')][string]$Mode,
    [Parameter(Mandatory = $true)][string]$ApprovalToken,
    [Parameter(Mandatory = $true)][ValidatePattern('^[A-Za-z0-9_.-]{1,128}$')][string]$ContainerName,
    [ValidateSet('kovian')][string]$Database = 'kovian',
    [ValidateSet('kovian')][string]$Username = 'kovian',
    [string]$BackupPath,
    [string]$ManifestPath,
    [string]$JarPath,
    [string]$EvidenceDirectory,
    [ValidateSet(5434)][int]$Port = 5434,
    [switch]$SkipPostgresStart,
    [switch]$PlanOnly
)

$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$targetSchema = 41
$requiredToken = if ($Mode -eq 'INITIALIZE_EMPTY') { 'INITIALIZE_EMPTY_DATABASE_V41' } else { 'APPLY_SCHEMA_V41' }
if ($ApprovalToken -cne $requiredToken) { throw "Approval token does not match mode '$Mode'." }
if ($Mode -eq 'UPGRADE_EXISTING' -and (-not $BackupPath -or -not $ManifestPath)) {
    throw 'UPGRADE_EXISTING requires a backup file and manifest.'
}
if ($Mode -eq 'INITIALIZE_EMPTY' -and ($BackupPath -or $ManifestPath)) {
    throw 'INITIALIZE_EMPTY must not reuse an existing backup.'
}

if (-not $PlanOnly) {
    if (Get-Process -Name 'kovian-desktop' -ErrorAction SilentlyContinue) {
        throw 'Close KOVIAN Desktop before running a schema migration.'
    }
    $javaProcesses = Get-CimInstance Win32_Process -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -in @('java.exe','javaw.exe') -and $_.CommandLine -match 'kovian-api-0\.1\.0-SNAPSHOT\.jar' }
    if ($javaProcesses) { throw 'A KOVIAN backend Java process is active. Close the application first.' }
}

if (-not $SkipPostgresStart) {
    $startScript = Join-Path $PSScriptRoot 'start-desktop-postgres.ps1'
    & powershell.exe -NoProfile -NonInteractive -ExecutionPolicy Bypass -File $startScript -Port $Port -ExpectedDatabase $Database -ExpectedUser $Username
    if ($LASTEXITCODE -ne 0) { throw 'Could not validate/start the dedicated PostgreSQL service.' }
}

$preflight = Join-Path $PSScriptRoot 'preflight-kovian-postgres.ps1'
$preflightOutput = & powershell.exe -NoProfile -NonInteractive -ExecutionPolicy Bypass -File $preflight -ContainerName $ContainerName -Database $Database -Username $Username
if ($LASTEXITCODE -ne 0) { throw 'Read-only PostgreSQL preflight failed.' }
try { $state = ($preflightOutput | Out-String) | ConvertFrom-Json } catch { throw 'Read-only PostgreSQL preflight returned invalid JSON.' }

if ($state.FailedMigrationCount -gt 0) { throw 'Flyway history has failed migrations; recovery is required.' }
if ($state.SchemaVersion -gt $targetSchema) { throw "Installed schema V$($state.SchemaVersion) is newer than approved V$targetSchema." }
if ($Mode -eq 'INITIALIZE_EMPTY') {
    if (-not $state.DatabaseEmpty -or $state.SchemaVersion -ne 0) {
        throw 'INITIALIZE_EMPTY requires no Flyway history and zero public relations.'
    }
} else {
    if ($state.DatabaseEmpty -or $state.SchemaVersion -lt 1) { throw 'UPGRADE_EXISTING requires an existing versioned database.' }
    if ($state.SchemaVersion -ge $targetSchema) { throw 'Database is already at or above the approved target.' }
    $verifyBackup = Join-Path $PSScriptRoot 'verify-kovian-postgres-backup.ps1'
    & powershell.exe -NoProfile -NonInteractive -ExecutionPolicy Bypass -File $verifyBackup -BackupPath $BackupPath -ManifestPath $ManifestPath
    if ($LASTEXITCODE -ne 0) { throw 'Backup restore verification failed; migration is blocked.' }
}

$migrationDirectory = Join-Path $repoRoot 'apps\api\src\main\resources\db\migration'
if (-not (Test-Path -LiteralPath $migrationDirectory -PathType Container)) {
    throw "Migration SQL directory not found: $migrationDirectory."
}
$migrations = @()
foreach ($file in Get-ChildItem -LiteralPath $migrationDirectory -File -Filter 'V*.sql') {
    $match = [regex]::Match($file.Name, '^V(\d+)__(.+)\.sql$')
    if (-not $match.Success) { continue }
    $content = [IO.File]::ReadAllText($file.FullName)
    if ([string]::IsNullOrWhiteSpace($content)) { throw "Empty migration: $($file.Name)" }
    $migrations += [pscustomobject]@{
        Version = [int]$match.Groups[1].Value
        File = $file.Name
        Sha256 = (Get-FileHash -LiteralPath $file.FullName -Algorithm SHA256).Hash.ToLowerInvariant()
        IsDestructive = [regex]::IsMatch($content, '\b(DROP\s+(TABLE|COLUMN|SCHEMA|TYPE|SEQUENCE)|TRUNCATE)\b', [Text.RegularExpressions.RegexOptions]::IgnoreCase)
    }
}
$migrations = @($migrations | Sort-Object Version)
for ($i = 1; $i -lt $migrations.Count; $i++) {
    if ($migrations[$i - 1].Version -eq $migrations[$i].Version) { throw "Duplicate migration version $($migrations[$i].Version)." }
}
$expectedVersions = if ($Mode -eq 'INITIALIZE_EMPTY') { @(1..$targetSchema) } else { @(($state.SchemaVersion + 1)..$targetSchema) }
$pending = @($migrations | Where-Object { $_.Version -gt $state.SchemaVersion -and $_.Version -le $targetSchema })
$foundVersions = @($pending | ForEach-Object { $_.Version })
$missingVersions = @($expectedVersions | Where-Object { $_ -notin $foundVersions })
if ($missingVersions.Count -gt 0) { throw "Missing migration versions: $($missingVersions -join ', ')." }
$destructive = @($pending | Where-Object { $_.IsDestructive })
if ($destructive.Count -gt 0) { throw "Destructive migrations blocked: $($destructive.File -join ', ')." }
if ($pending.Count -ne ($targetSchema - $state.SchemaVersion)) { throw 'Migration inventory is not a contiguous approved range.' }

$backupEvidence = $null
if ($Mode -eq 'UPGRADE_EXISTING') {
    $resolvedBackup = (Resolve-Path -LiteralPath $BackupPath).Path
    $resolvedManifest = (Resolve-Path -LiteralPath $ManifestPath).Path
    $backupFile = Get-Item -LiteralPath $resolvedBackup
    if ($backupFile.PSIsContainer -or $backupFile.Length -lt 128) { throw 'Backup file is absent or truncated.' }
    $manifest = Get-Content -LiteralPath $resolvedManifest -Raw | ConvertFrom-Json
    if ($manifest.format -ne 'postgres-custom' -or $manifest.verifiedRestore -ne $true) { throw 'Backup has no successful isolated restore proof.' }
    if ([string]$manifest.database -ne $Database) { throw 'Backup database does not match target database.' }
    if ([string]$manifest.schemaVersion -notin @("$($state.SchemaVersion)", "V$($state.SchemaVersion)")) { throw 'Backup schema does not match installed schema.' }
    if ([string]$manifest.verifiedRestoreFlywayVersion -ne "$($state.SchemaVersion)") { throw 'Verified restore schema does not match installed schema.' }
    try {
        $createdAt = [DateTimeOffset]::Parse([string]$manifest.createdAtUtc).ToUniversalTime()
        $verifiedAt = [DateTimeOffset]::Parse([string]$manifest.verifiedRestoreAtUtc).ToUniversalTime()
    } catch { throw 'Backup timestamps are invalid.' }
    $now = [DateTimeOffset]::UtcNow
    if ($verifiedAt -lt $createdAt -or $verifiedAt -gt $now -or ($now - $createdAt).TotalHours -gt 24 -or ($now - $verifiedAt).TotalHours -gt 24) {
        throw 'Backup and restore verification must both be less than 24 hours old.'
    }
    $encrypted = ($null -ne $manifest.clientSideEncryption) -and ($manifest.clientSideEncryption.enabled -eq $true)
    if ($encrypted) {
        if ([string]$manifest.clientSideEncryption.encryptedFile -ne [IO.Path]::GetFileName($resolvedBackup)) { throw 'Encrypted backup filename mismatch.' }
        if ([long]$manifest.clientSideEncryption.encryptedBytes -ne $backupFile.Length) { throw 'Encrypted backup size mismatch.' }
        $expectedHash = [string]$manifest.clientSideEncryption.encryptedSha256
    } else {
        if ([string]$manifest.file -ne [IO.Path]::GetFileName($resolvedBackup)) { throw 'Backup filename mismatch.' }
        if ([long]$manifest.bytes -ne $backupFile.Length) { throw 'Backup size mismatch.' }
        $expectedHash = [string]$manifest.sha256
    }
    $actualHash = (Get-FileHash -LiteralPath $resolvedBackup -Algorithm SHA256).Hash.ToLowerInvariant()
    if ([string]::IsNullOrWhiteSpace($expectedHash) -or $actualHash -ne $expectedHash.ToLowerInvariant()) { throw 'Backup SHA-256 mismatch.' }
    $backupEvidence = [pscustomobject]@{ Path = $resolvedBackup; Sha256 = $actualHash }
}

$javaCandidates = @()
if ($env:KOVIAN_JAVA_HOME) { $javaCandidates += Join-Path $env:KOVIAN_JAVA_HOME 'bin\java.exe' }
if ($env:JAVA_HOME) { $javaCandidates += Join-Path $env:JAVA_HOME 'bin\java.exe' }
$javaCandidates += Join-Path $repoRoot 'artifacts\private-install\runtime\java-runtime\bin\java.exe'
$javaPath = $javaCandidates | Where-Object { Test-Path -LiteralPath $_ -PathType Leaf } | Select-Object -First 1
if (-not $javaPath) { $javaPath = (Get-Command java -ErrorAction Stop).Source }
$java = (Resolve-Path -LiteralPath $javaPath).Path

if (-not $JarPath) {
    $jarCandidates = @(
        (Join-Path $repoRoot 'artifacts\private-install\kovian-api-0.1.0-SNAPSHOT.jar'),
        (Join-Path $repoRoot 'apps\api\target\kovian-api-0.1.0-SNAPSHOT.jar'),
        (Join-Path $repoRoot 'kovian-api-0.1.0-SNAPSHOT.jar'),
        (Join-Path $PSScriptRoot 'kovian-api-0.1.0-SNAPSHOT.jar')
    )
    $JarPath = $jarCandidates | Where-Object { Test-Path -LiteralPath $_ -PathType Leaf } | Select-Object -First 1
}
if (-not $JarPath -or -not (Test-Path -LiteralPath $JarPath -PathType Leaf)) { throw 'Backend JAR not found; pass -JarPath.' }
$JarPath = (Resolve-Path -LiteralPath $JarPath).Path

$plan = [pscustomobject]@{
    authorized = $true
    freshDatabase = ($Mode -eq 'INITIALIZE_EMPTY')
    databaseName = $Database
    installedSchema = [int]$state.SchemaVersion
    targetSchema = $targetSchema
    pending = @($pending | ForEach-Object { [pscustomobject]@{ version = $_.Version; file = $_.File; sha256 = $_.Sha256 } })
    backupPath = if ($backupEvidence) { $backupEvidence.Path } else { $null }
    backupSha256 = if ($backupEvidence) { $backupEvidence.Sha256 } else { $null }
    approvedSchemaVersion = $targetSchema
    validatedAt = [DateTimeOffset]::UtcNow.ToString('o')
    executionPerformed = $false
}

$artifactDir = if ($EvidenceDirectory) {
    $EvidenceDirectory
} elseif (Test-Path -LiteralPath (Join-Path $repoRoot 'package.json') -PathType Leaf) {
    Join-Path $repoRoot 'artifacts\migrations'
} else {
    Join-Path $env:LOCALAPPDATA 'KOVIAN\migrations'
}
New-Item -ItemType Directory -Force -Path $artifactDir | Out-Null
$timestamp = [DateTime]::UtcNow.ToString('yyyyMMddTHHmmssZ')
$planPath = Join-Path $artifactDir "migration-plan-$timestamp.json"
[IO.File]::WriteAllText($planPath, ($plan | ConvertTo-Json -Depth 8), [Text.UTF8Encoding]::new($false))
Write-Output "Authorized migration plan: $planPath"
Write-Output "Database: $Database | V$($state.SchemaVersion) -> V$targetSchema | Pending: $($plan.pending.Count)"
if ($PlanOnly) { Write-Output 'PLAN_ONLY: no migration executed.'; return }
if (-not $PSCmdlet.ShouldProcess("$Database V$($state.SchemaVersion) -> V$targetSchema", 'Apply explicitly authorized Flyway migrations')) { return }

if (Get-Process -Name 'kovian-desktop' -ErrorAction SilentlyContinue) { throw 'KOVIAN Desktop started after authorization; migration aborted.' }
$javaProcesses = Get-CimInstance Win32_Process -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -in @('java.exe','javaw.exe') -and $_.CommandLine -match 'kovian-api-0\.1\.0-SNAPSHOT\.jar' }
if ($javaProcesses) { throw 'KOVIAN backend started after authorization; migration aborted.' }

$preApplyOutput = & powershell.exe -NoProfile -NonInteractive -ExecutionPolicy Bypass -File $preflight -ContainerName $ContainerName -Database $Database -Username $Username
if ($LASTEXITCODE -ne 0) { throw 'Final read-only preflight failed.' }
$preApplyState = ($preApplyOutput | Out-String) | ConvertFrom-Json
if ($preApplyState.SchemaVersion -ne $state.SchemaVersion -or $preApplyState.FailedMigrationCount -ne 0 -or ($Mode -eq 'INITIALIZE_EMPTY' -and -not $preApplyState.DatabaseEmpty)) {
    throw 'Database state changed after authorization; migration aborted.'
}

if ($backupEvidence) {
    $currentBackupHash = (Get-FileHash -LiteralPath $backupEvidence.Path -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($currentBackupHash -ne $backupEvidence.Sha256) {
        throw 'Backup file changed after authorization. No migration was started.'
    }
}
$env:KOVIAN_DESKTOP_VAULT_DIR = if ($env:KOVIAN_DESKTOP_VAULT_DIR) { $env:KOVIAN_DESKTOP_VAULT_DIR } else { Join-Path $env:LOCALAPPDATA 'KOVIAN\vault' }
$migrationLog = Join-Path $artifactDir "migration-process-$timestamp.log"
$javaArgs = @('-jar', $JarPath, '--spring.profiles.active=desktop,desktop-migrate', '--spring.flyway.enabled=true', "--spring.flyway.target=$targetSchema")
& $java @javaArgs *> $migrationLog
$javaExit = $LASTEXITCODE
if ($javaExit -ne 0) {
    Get-Content -LiteralPath $migrationLog -Tail 100 -ErrorAction SilentlyContinue
    throw "Flyway migration failed with exit code $javaExit. Inspect history and restore the verified backup if needed."
}

$finalOutput = & powershell.exe -NoProfile -NonInteractive -ExecutionPolicy Bypass -File $preflight -ContainerName $ContainerName -Database $Database -Username $Username
if ($LASTEXITCODE -ne 0) { throw 'Post-migration read-only preflight failed.' }
$finalState = ($finalOutput | Out-String) | ConvertFrom-Json
if ($finalState.SchemaVersion -ne $targetSchema -or $finalState.FailedMigrationCount -ne 0) {
    throw "Post-migration verification failed: schema V$($finalState.SchemaVersion), failed migrations $($finalState.FailedMigrationCount)."
}

$result = [pscustomobject]@{
    CompletedAtUtc = [DateTime]::UtcNow.ToString('o')
    Database = $Database
    Mode = $Mode
    PreviousSchema = $state.SchemaVersion
    TargetSchema = $targetSchema
    FinalSchema = $finalState.SchemaVersion
    FailedMigrationCount = $finalState.FailedMigrationCount
    BackupPath = if ($backupEvidence) { $backupEvidence.Path } else { $null }
    AuthorizationPlan = $planPath
    MigrationLog = $migrationLog
    ExecutionPerformed = $true
}
$resultPath = Join-Path $artifactDir "migration-result-$timestamp.json"
[IO.File]::WriteAllText($resultPath, ($result | ConvertTo-Json -Depth 8), [Text.UTF8Encoding]::new($false))
$result | Format-List
Write-Output "Migration evidence: $resultPath"
