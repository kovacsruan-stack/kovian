[CmdletBinding()]
param(
    [ValidateRange(30, 300)]
    [int]$StartupTimeoutSeconds = 180,

    [string]$Version,
    [switch]$KeepArtifactsOnFailure
)

$ErrorActionPreference = "Stop"
$repoRoot = Split-Path -Parent $PSScriptRoot
$installerRoot = Join-Path $repoRoot "artifacts\installers"

if (-not $Version) {
    $latestNsis = Get-ChildItem -LiteralPath $installerRoot -File -Filter "KOVIAN_*_x64-setup.exe" -ErrorAction SilentlyContinue |
        Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if ($latestNsis -and $latestNsis.Name -match "^KOVIAN_(.+)_x64-setup\.exe$") {
        $Version = $Matches[1]
    } else {
        $Version = "1.0.1"
    }
}

$msiPath = Join-Path $installerRoot "KOVIAN_${Version}_x64_en-US.msi"
$nsisPath = Join-Path $installerRoot "KOVIAN_${Version}_x64-setup.exe"
$evaluationRoot = Join-Path $env:TEMP ("kovian-installer-qa-" + [guid]::NewGuid().ToString("N"))
$msiRoot = Join-Path $evaluationRoot "msi"
$nsisRoot = Join-Path $evaluationRoot "nsis"
$containerName = "kovian-installer-qa-" + [guid]::NewGuid().ToString("N").Substring(0, 10)
$apiProcess = $null
$verificationSucceeded = $false
$containerCreated = $false
$databasePort = 0
$apiPort = 0
$dbPassword = "KovianQa-" + [guid]::NewGuid().ToString("N")
$appPassword = "KovianApp-" + [guid]::NewGuid().ToString("N")
$sessionToken = "KOVIAN-QA-" + [guid]::NewGuid().ToString("N") + [guid]::NewGuid().ToString("N")
$envNames = @(
    "KOVIAN_DATABASE_URL", "KOVIAN_DATABASE_USERNAME", "KOVIAN_DATABASE_APP_PASSWORD",
    "KOVIAN_DATABASE_MIGRATOR_USERNAME", "KOVIAN_DATABASE_PASSWORD",
    "KOVIAN_DESKTOP_API_PORT", "KOVIAN_DESKTOP_AUTH_ENABLED", "KOVIAN_DESKTOP_SESSION_TOKEN",
    "KOVIAN_DESKTOP_VAULT_DIR", "KOVIAN_DESKTOP_UPDATER_DIR", "SERVER_ADDRESS"
)
$previousEnvironment = @{}
foreach ($name in $envNames) {
    $previousEnvironment[$name] = [Environment]::GetEnvironmentVariable($name, "Process")
}

function Get-FreeLoopbackPort {
    $listener = [System.Net.Sockets.TcpListener]::new([System.Net.IPAddress]::Loopback, 0)
    try {
        $listener.Start()
        return [int]$listener.LocalEndpoint.Port
    }
    finally {
        $listener.Stop()
    }
}

function Find-RequiredPackageFile {
    param([System.IO.FileInfo[]]$Files, [string]$Name, [string]$Installer)
    $match = $Files | Where-Object { $_.Name -eq $Name } | Select-Object -First 1
    if (-not $match) {
        throw "$Installer package is missing required resource '$Name'."
    }
    return $match
}

try {
    if (-not (Test-Path -LiteralPath $msiPath -PathType Leaf)) {
        throw "MSI not found: $msiPath. Run scripts\build-windows-installer.ps1 first."
    }
    if (-not (Test-Path -LiteralPath $nsisPath -PathType Leaf)) {
        throw "NSIS installer not found: $nsisPath. Run scripts\build-windows-installer.ps1 first."
    }

    New-Item -ItemType Directory -Force -Path $msiRoot, $nsisRoot | Out-Null
    $databasePort = Get-FreeLoopbackPort
    $apiPort = Get-FreeLoopbackPort
    while ($apiPort -eq $databasePort) { $apiPort = Get-FreeLoopbackPort }

    Write-Host "=== INSTALLER HASHES AND SIGNATURE STATUS ===" -ForegroundColor Cyan
    foreach ($path in @($msiPath, $nsisPath)) {
        $file = Get-Item -LiteralPath $path
        $signature = Get-AuthenticodeSignature -FilePath $path
        [pscustomobject]@{
            Path = $file.FullName
            Bytes = $file.Length
            SHA256 = (Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash
            Authenticode = $signature.Status
        } | Format-List
    }

    Write-Host "=== MSI ADMINISTRATIVE EXTRACTION ===" -ForegroundColor Cyan
    $quotedMsi = [char]34 + $msiPath + [char]34
    $quotedTarget = [char]34 + $msiRoot + [char]34
    $msiArguments = "/a $quotedMsi /qn TARGETDIR=$quotedTarget"
    $msiResult = Start-Process -FilePath "msiexec.exe" -ArgumentList $msiArguments -Wait -PassThru
    if ($msiResult.ExitCode -ne 0) {
        throw "MSI administrative extraction failed with exit code $($msiResult.ExitCode)."
    }

    Write-Host "=== NSIS SILENT INSTALLATION ===" -ForegroundColor Cyan
    $nsisResult = Start-Process -FilePath $nsisPath -ArgumentList @("/S", "/D=$nsisRoot") -Wait -PassThru
    if ($nsisResult.ExitCode -ne 0) {
        throw "NSIS silent installation failed with exit code $($nsisResult.ExitCode)."
    }

    $msiFiles = @(Get-ChildItem -LiteralPath $msiRoot -Recurse -File)
    $nsisFiles = @(Get-ChildItem -LiteralPath $nsisRoot -Recurse -File)
    $msiJar = Find-RequiredPackageFile -Files $msiFiles -Name "kovian-api-0.1.0-SNAPSHOT.jar" -Installer "MSI"
    $nsisJar = Find-RequiredPackageFile -Files $nsisFiles -Name "kovian-api-0.1.0-SNAPSHOT.jar" -Installer "NSIS"
    $msiJava = Find-RequiredPackageFile -Files $msiFiles -Name "java.exe" -Installer "MSI"
    $null = Find-RequiredPackageFile -Files $msiFiles -Name "start-desktop-postgres.ps1" -Installer "MSI"
    $null = Find-RequiredPackageFile -Files $msiFiles -Name "docker-compose.desktop-postgres.yml" -Installer "MSI"
    $null = Find-RequiredPackageFile -Files $msiFiles -Name "kovian-desktop.exe" -Installer "MSI"
    $null = Find-RequiredPackageFile -Files $nsisFiles -Name "kovian-api-0.1.0-SNAPSHOT.jar" -Installer "NSIS"
    $null = Find-RequiredPackageFile -Files $nsisFiles -Name "java.exe" -Installer "NSIS"
    foreach ($resourceName in @(
        "backup-kovian-postgres.ps1",
        "verify-kovian-postgres-backup.ps1",
        "preflight-kovian-postgres.ps1",
        "migrate-kovian-desktop.ps1",
        "V41__kovian_ai_physical_evaluation_and_evolution.sql",
        "CONTROLLED_MIGRATIONS.md"
    )) {
        $null = Find-RequiredPackageFile -Files $msiFiles -Name $resourceName -Installer "MSI"
        $null = Find-RequiredPackageFile -Files $nsisFiles -Name $resourceName -Installer "NSIS"
    }
    $null = Find-RequiredPackageFile -Files $nsisFiles -Name "start-desktop-postgres.ps1" -Installer "NSIS"
    $null = Find-RequiredPackageFile -Files $nsisFiles -Name "docker-compose.desktop-postgres.yml" -Installer "NSIS"
    $null = Find-RequiredPackageFile -Files $nsisFiles -Name "kovian-desktop.exe" -Installer "NSIS"

    $sourceJar = Join-Path $repoRoot "artifacts\private-install\kovian-api-0.1.0-SNAPSHOT.jar"
    if (-not (Test-Path -LiteralPath $sourceJar -PathType Leaf)) {
        throw "Packaged source JAR is missing: '$sourceJar'."
    }
    $sourceJarHash = (Get-FileHash -LiteralPath $sourceJar -Algorithm SHA256).Hash
    $msiJarHash = (Get-FileHash -LiteralPath $msiJar.FullName -Algorithm SHA256).Hash
    $nsisJarHash = (Get-FileHash -LiteralPath $nsisJar.FullName -Algorithm SHA256).Hash
    if ($msiJarHash -ne $sourceJarHash -or $nsisJarHash -ne $sourceJarHash) {
        throw "MSI/NSIS backend JAR differs from the verified source artifact. source=$sourceJarHash msi=$msiJarHash nsis=$nsisJarHash"
    }

    Write-Host "MSI and NSIS contain the same verified backend JAR, launcher, Java runtime, PostgreSQL bootstrap, backup/restore and controlled migration resources." -ForegroundColor Green

    Write-Host "=== PRIVATE JAVA RUNTIME ===" -ForegroundColor Cyan
    $javaStdout = Join-Path $evaluationRoot "java-version.stdout.log"
    $javaStderr = Join-Path $evaluationRoot "java-version.stderr.log"
    $javaVersion = Start-Process -FilePath $msiJava.FullName -ArgumentList "-version" -Wait -PassThru -NoNewWindow -RedirectStandardOutput $javaStdout -RedirectStandardError $javaStderr
    Get-Content -LiteralPath $javaStdout, $javaStderr -ErrorAction SilentlyContinue | ForEach-Object { Write-Host $_ }
    $javaVersionOutput = (Get-Content -LiteralPath $javaStdout, $javaStderr -Raw -ErrorAction SilentlyContinue | Out-String)
    if ($javaVersion.ExitCode -ne 0 -or $javaVersionOutput -notmatch 'version "21(?:\.|")') {
        throw "Packaged Java runtime must be Java 21 and exit successfully."
    }

    Write-Host "=== DISPOSABLE POSTGRESQL 16 ===" -ForegroundColor Cyan
    $publish = "127.0.0.1:$databasePort" + ":5432"
    docker run --detach --name $containerName --label "kovian.scope=installer-qa" --publish $publish --env POSTGRES_DB=kovian --env POSTGRES_USER=kovian --env "POSTGRES_PASSWORD=$dbPassword" postgres:16-alpine
    if ($LASTEXITCODE -ne 0) {
        throw "Could not start disposable PostgreSQL 16 container."
    }
    $containerCreated = $true

    $databaseReady = $false
    $attempts = [Math]::Ceiling($StartupTimeoutSeconds / 2)
    for ($i = 0; $i -lt $attempts; $i++) {
        docker exec $containerName pg_isready -U kovian -d kovian *> $null
        if ($LASTEXITCODE -eq 0) {
            $databaseReady = $true
            break
        }
        Start-Sleep -Seconds 2
    }
    if (-not $databaseReady) {
        throw "Disposable PostgreSQL did not become ready within $StartupTimeoutSeconds seconds."
    }

    $escapedAppPassword = $appPassword.Replace("'", "''")
    $createAppRole = "CREATE ROLE kovian_app WITH LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE PASSWORD '$escapedAppPassword';"
    docker exec $containerName psql -v ON_ERROR_STOP=1 -U kovian -d kovian -c $createAppRole
    if ($LASTEXITCODE -ne 0) {
        throw "Could not provision the restricted application login role."
    }

    $env:KOVIAN_DATABASE_URL = "jdbc:postgresql://127.0.0.1:$databasePort/kovian"
    $env:KOVIAN_DATABASE_USERNAME = "kovian_app"
    $env:KOVIAN_DATABASE_APP_PASSWORD = $appPassword
    $env:KOVIAN_DATABASE_MIGRATOR_USERNAME = "kovian"
    $env:KOVIAN_DATABASE_PASSWORD = $dbPassword
    $env:KOVIAN_DESKTOP_API_PORT = "$apiPort"
    $env:KOVIAN_DESKTOP_AUTH_ENABLED = "true"
    $env:KOVIAN_DESKTOP_SESSION_TOKEN = $sessionToken
    $env:KOVIAN_DESKTOP_VAULT_DIR = Join-Path $evaluationRoot "vault"
    $env:KOVIAN_DESKTOP_UPDATER_DIR = Join-Path $evaluationRoot "updates"
    $env:SERVER_ADDRESS = "127.0.0.1"

    Write-Host "=== PACKAGED MIGRATION TOOLCHAIN PREFLIGHT (DISPOSABLE DATABASE) ===" -ForegroundColor Cyan
    $packagedPreflight = Find-RequiredPackageFile -Files $msiFiles -Name "preflight-kovian-postgres.ps1" -Installer "MSI"
    $packagedMigrationTool = Find-RequiredPackageFile -Files $msiFiles -Name "migrate-kovian-desktop.ps1" -Installer "MSI"
    $emptyDatabaseReport = & powershell.exe -NoProfile -NonInteractive -ExecutionPolicy Bypass -File $packagedPreflight.FullName -ContainerName $containerName -Database kovian -Username kovian
    if ($LASTEXITCODE -ne 0) { throw "Packaged read-only preflight failed against the disposable database." }
    $emptyDatabaseState = ($emptyDatabaseReport | Out-String) | ConvertFrom-Json
    if (-not $emptyDatabaseState.DatabaseEmpty -or $emptyDatabaseState.SchemaVersion -ne 0 -or $emptyDatabaseState.PublicRelationCount -ne 0) {
        throw "Fresh disposable database was not correctly identified as empty."
    }
    $migrationPlanOutput = & powershell.exe -NoProfile -NonInteractive -ExecutionPolicy Bypass -File $packagedMigrationTool.FullName -Mode INITIALIZE_EMPTY -ApprovalToken INITIALIZE_EMPTY_DATABASE_V41 -ContainerName $containerName -Database kovian -Username kovian -JarPath $msiJar.FullName -EvidenceDirectory (Join-Path $evaluationRoot "migration-evidence") -SkipPostgresStart -PlanOnly
    if ($LASTEXITCODE -ne 0) { throw "Packaged migration executor could not produce a fresh-install plan." }
    Write-Host "Packaged migration tool produced a no-write V1-V41 plan on an empty disposable database." -ForegroundColor Green
    Write-Host "=== CONTROLLED FIRST-INSTALL SCHEMA BOOTSTRAP (DISPOSABLE DATABASE) ===" -ForegroundColor Cyan
    $migrationStdoutLog = Join-Path $evaluationRoot "migration-bootstrap.stdout.log"
    $migrationStderrLog = Join-Path $evaluationRoot "migration-bootstrap.stderr.log"
    $migrationProcess = Start-Process -FilePath $msiJava.FullName -ArgumentList @(
        "-jar", $msiJar.FullName,
        "--spring.profiles.active=desktop,desktop-migrate",
        "--spring.flyway.enabled=true",
        "--spring.flyway.target=41"
    ) -WorkingDirectory $evaluationRoot -Wait -PassThru -NoNewWindow -RedirectStandardOutput $migrationStdoutLog -RedirectStandardError $migrationStderrLog
    if ($migrationProcess.ExitCode -ne 0) {
        Get-Content -LiteralPath $migrationStdoutLog, $migrationStderrLog -Tail 100 -ErrorAction SilentlyContinue
        throw "Controlled Flyway first-install process failed with exit code $($migrationProcess.ExitCode)."
    }
    $expectedMigrationCount = @(Get-ChildItem -LiteralPath (Join-Path $repoRoot "apps\api\src\main\resources\db\migration") -Filter "V*.sql" -File | Where-Object {
        $_.Name -match '^V(\d+)__' -and [int]$Matches[1] -le 41
    }).Count
    $migrationCount = docker exec $containerName psql -U kovian -d kovian -Atc "SELECT count(*) FROM flyway_schema_history WHERE success = true AND type = 'SQL' AND version IS NOT NULL AND version::integer <= 41"
    if ($LASTEXITCODE -ne 0 -or [int]$migrationCount -ne $expectedMigrationCount -or [int]$migrationCount -ne 41) {
        throw "Expected exactly 41 successful V1-V41 migrations in the disposable first-install database; found '$migrationCount'."
    }
    $maxAppliedVersion = docker exec $containerName psql -U kovian -d kovian -Atc "SELECT COALESCE(MAX(version::integer), 0) FROM flyway_schema_history WHERE success = true AND version IS NOT NULL"
    if ($LASTEXITCODE -ne 0 -or [int]$maxAppliedVersion -ne 41) {
        throw "Expected maximum applied migration V41; found '$maxAppliedVersion'."
    }
    $unexpectedV42 = docker exec $containerName psql -U kovian -d kovian -Atc "SELECT count(*) FROM flyway_schema_history WHERE version = '42' AND success = true"
    if ($LASTEXITCODE -ne 0 -or $unexpectedV42 -ne "0") {
        throw "V42 must remain outside the approved installer schema; found '$unexpectedV42' successful V42 row(s)."
    }
    $failedBootstrapMigrations = docker exec $containerName psql -U kovian -d kovian -Atc "SELECT count(*) FROM flyway_schema_history WHERE success = false"
    if ($LASTEXITCODE -ne 0 -or $failedBootstrapMigrations -ne "0") {
        throw "First-install migration history contains failed rows: '$failedBootstrapMigrations'."
    }
    Write-Host "Disposable first-install schema initialized and verified at V41; V42 was excluded." -ForegroundColor Green
    $stdoutLog = Join-Path $evaluationRoot "installed-api.stdout.log"
    $stderrLog = Join-Path $evaluationRoot "installed-api.stderr.log"
    Write-Host "=== START INSTALLED SPRING BOOT JAR ===" -ForegroundColor Cyan
    $apiProcess = Start-Process -FilePath $msiJava.FullName -ArgumentList @("-jar", $msiJar.FullName, "--spring.profiles.active=desktop") -WorkingDirectory $evaluationRoot -RedirectStandardOutput $stdoutLog -RedirectStandardError $stderrLog -PassThru

    $apiHealthy = $false
    for ($i = 0; $i -lt $attempts; $i++) {
        if ($apiProcess.HasExited) {
            Get-Content -LiteralPath $stdoutLog -Tail 80 -ErrorAction SilentlyContinue
            Get-Content -LiteralPath $stderrLog -Tail 80 -ErrorAction SilentlyContinue
            throw "Installed Spring Boot process exited with code $($apiProcess.ExitCode)."
        }
        try {
            $health = Invoke-RestMethod -Uri "http://127.0.0.1:$apiPort/actuator/health" -TimeoutSec 3
            if ($health.status -eq "UP") {
                $apiHealthy = $true
                break
            }
        }
        catch {
            Start-Sleep -Seconds 2
        }
    }
    if (-not $apiHealthy) {
        Get-Content -LiteralPath $stdoutLog -Tail 100 -ErrorAction SilentlyContinue
        Get-Content -LiteralPath $stderrLog -Tail 100 -ErrorAction SilentlyContinue
        throw "Installed Spring Boot JAR did not reach HEALTH=UP."
    }
    Write-Host "Actuator health: UP" -ForegroundColor Green

    Write-Host "=== DESKTOP AUTHENTICATION NEGATIVE TEST ===" -ForegroundColor Cyan
    $unauthenticatedRejected = $false
    try {
        Invoke-RestMethod -Uri "http://127.0.0.1:$apiPort/api/desktop/runtime/status" -TimeoutSec 5 | Out-Null
    }
    catch {
        $statusCode = 0
        if ($_.Exception.Response) {
            $statusCode = [int]$_.Exception.Response.StatusCode
        }
        if ($statusCode -in 401, 403) {
            $unauthenticatedRejected = $true
        }
        else {
            throw
        }
    }
    if (-not $unauthenticatedRejected) {
        throw "Unauthenticated desktop runtime endpoint was not rejected."
    }

    Write-Host "=== DESKTOP AUTHENTICATION POSITIVE AND REPLAY TESTS ===" -ForegroundColor Cyan
    $headers = @{
        "X-Kovian-Desktop-Token" = $sessionToken
        "X-Kovian-Desktop-Client" = "tauri-v2"
        "X-Kovian-Desktop-Timestamp" = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds().ToString()
        "X-Kovian-Desktop-Nonce" = [guid]::NewGuid().ToString("N")
        "Origin" = "http://tauri.localhost"
    }
    $runtimeStatus = Invoke-RestMethod -Uri "http://127.0.0.1:$apiPort/api/desktop/runtime/status" -Headers $headers -TimeoutSec 10
    if ($runtimeStatus.edition -ne "private-windows-desktop" -or $runtimeStatus.desktopShell -ne "tauri-v2" -or -not $runtimeStatus.localAuthEnabled -or -not $runtimeStatus.loopbackOnly) {
        throw "Desktop runtime status did not match the private desktop security contract."
    }

    $replayRejected = $false
    try {
        Invoke-RestMethod -Uri "http://127.0.0.1:$apiPort/api/desktop/runtime/status" -Headers $headers -TimeoutSec 5 | Out-Null
    }
    catch {
        $statusCode = 0
        if ($_.Exception.Response) {
            $statusCode = [int]$_.Exception.Response.StatusCode
        }
        if ($statusCode -in 401, 403) {
            $replayRejected = $true
        }
        else {
            throw
        }
    }
    if (-not $replayRejected) {
        throw "Desktop replay protection accepted a duplicate nonce."
    }

    Write-Host "=== FIRST ACCESS WORKSPACE PROVISIONING E2E ===" -ForegroundColor Cyan
    $qaIdempotencyKey = "installer-qa-" + [guid]::NewGuid().ToString("N")
    $qaWorkspaceName = "KOVIAN QA " + [guid]::NewGuid().ToString("N").Substring(0, 8)
    $qaWorkspacePayload = @{
        businessName = $qaWorkspaceName
        idempotencyKey = $qaIdempotencyKey
        businessType = "FITNESS"
        timezone = "America/Sao_Paulo"
        phone = "+5538999990000"
        website = $null
    }
    function New-DesktopRequestHeaders {
        return @{
            "X-Kovian-Desktop-Token" = $sessionToken
            "X-Kovian-Desktop-Client" = "tauri-v2"
            "X-Kovian-Desktop-Timestamp" = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds().ToString()
            "X-Kovian-Desktop-Nonce" = [guid]::NewGuid().ToString("N")
            "Origin" = "http://tauri.localhost"
        }
    }
    $provisionedWorkspace = Invoke-RestMethod -Uri "http://127.0.0.1:$apiPort/api/onboarding/workspaces" -Method Post -Headers (New-DesktopRequestHeaders) -ContentType "application/json" -Body ($qaWorkspacePayload | ConvertTo-Json -Compress) -TimeoutSec 20
    if ($provisionedWorkspace.role -ne "OWNER" -or $provisionedWorkspace.replayed -ne $false -or -not $provisionedWorkspace.tenantId -or -not $provisionedWorkspace.tenantSlug) {
        throw "First-access workspace provisioning returned an invalid owner workspace response."
    }
    $replayedWorkspace = Invoke-RestMethod -Uri "http://127.0.0.1:$apiPort/api/onboarding/workspaces" -Method Post -Headers (New-DesktopRequestHeaders) -ContentType "application/json" -Body ($qaWorkspacePayload | ConvertTo-Json -Compress) -TimeoutSec 20
    if ($replayedWorkspace.tenantId -ne $provisionedWorkspace.tenantId -or $replayedWorkspace.replayed -ne $true) {
        throw "First-access provisioning did not return the original workspace on an idempotent replay."
    }
    $conflictPayload = $qaWorkspacePayload.Clone()
    $conflictPayload.businessName = $qaWorkspaceName + " changed"
    $conflictRejected = $false
    try {
        Invoke-RestMethod -Uri "http://127.0.0.1:$apiPort/api/onboarding/workspaces" -Method Post -Headers (New-DesktopRequestHeaders) -ContentType "application/json" -Body ($conflictPayload | ConvertTo-Json -Compress) -TimeoutSec 20 | Out-Null
    }
    catch {
        $statusCode = 0
        if ($_.Exception.Response) { $statusCode = [int]$_.Exception.Response.StatusCode }
        if ($statusCode -eq 409) { $conflictRejected = $true } else { throw }
    }
    if (-not $conflictRejected) { throw "First-access provisioning accepted a changed payload with a reused idempotency key." }
    Write-Host "First access: owner workspace created, replay returned the same tenant, and changed-payload replay rejected." -ForegroundColor Green
    Write-Host "=== MIGRATION, FORCE RLS AND ROLE ASSERTIONS ===" -ForegroundColor Cyan
    $expectedMigrationCount = 41
    $migrationCount = docker exec $containerName psql -U kovian -d kovian -Atc "SELECT count(*) FROM flyway_schema_history WHERE success = true AND type = 'SQL' AND version IS NOT NULL AND version::integer <= 41"
    if ($LASTEXITCODE -ne 0 -or [int]$migrationCount -ne $expectedMigrationCount) {
        throw "Expected $expectedMigrationCount successful versioned migrations from source; found '$migrationCount'."
    }

    $failedMigrations = docker exec $containerName psql -U kovian -d kovian -Atc "SELECT count(*) FROM flyway_schema_history WHERE success = false"
    if ($LASTEXITCODE -ne 0 -or $failedMigrations -ne "0") {
        throw "Flyway history contains failed migrations: '$failedMigrations'."
    }

    $rlsCoverage = docker exec $containerName psql -U kovian -d kovian -Atc "SELECT count(*) || '|' || count(*) FILTER (WHERE relrowsecurity AND relforcerowsecurity) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace WHERE n.nspname = 'public' AND c.relkind IN ('r','p') AND c.relname <> 'flyway_schema_history'"
    if ($LASTEXITCODE -ne 0) {
        throw "Could not query PostgreSQL RLS coverage."
    }
    $rlsParts = $rlsCoverage.Split("|")
    if ($rlsParts.Count -ne 2 -or $rlsParts[0] -ne $rlsParts[1] -or [int]$rlsParts[0] -lt 1) {
        throw "FORCE RLS does not cover every public application table: '$rlsCoverage'."
    }

    $tablesWithoutPolicies = docker exec $containerName psql -U kovian -d kovian -Atc "SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace WHERE n.nspname = 'public' AND c.relkind IN ('r','p') AND c.relname <> 'flyway_schema_history' AND c.relrowsecurity AND NOT EXISTS (SELECT 1 FROM pg_policies p WHERE p.schemaname = n.nspname AND p.tablename = c.relname)"
    if ($LASTEXITCODE -ne 0 -or $tablesWithoutPolicies -ne "0") {
        throw "FORCE RLS tables without policies were detected: '$tablesWithoutPolicies'."
    }

    $appRoleFlags = docker exec $containerName psql -U kovian -d kovian -Atc "SELECT rolsuper || '|' || rolbypassrls || '|' || rolcreatedb || '|' || rolcreaterole || '|' || rolcanlogin FROM pg_roles WHERE rolname = 'kovian_app'"
    if ($LASTEXITCODE -ne 0 -or $appRoleFlags -ne "false|false|false|false|true") {
        throw "Application role has unexpected privileges: '$appRoleFlags'."
    }

    $runtimeMembership = docker exec $containerName psql -U kovian -d kovian -Atc "SELECT pg_has_role('kovian_app', 'kovian_runtime', 'MEMBER')"
    if ($LASTEXITCODE -ne 0 -or $runtimeMembership -ne "t") {
        throw "kovian_app is not a member of kovian_runtime."
    }

    $releaseRoleFlags = docker exec $containerName psql -U kovian -d kovian -Atc "SELECT rolsuper || '|' || rolbypassrls || '|' || rolcreatedb || '|' || rolcreaterole || '|' || rolcanlogin FROM pg_roles WHERE rolname = 'kovian_release_manager'"
    if ($LASTEXITCODE -ne 0 -or $releaseRoleFlags -ne "false|false|false|false|false") {
        throw "Release manager role must be NOLOGIN and unprivileged: '$releaseRoleFlags'."
    }

    $releaseManagerMembership = docker exec $containerName psql -U kovian -d kovian -Atc "SELECT pg_has_role('kovian_app', 'kovian_release_manager', 'MEMBER')"
    if ($LASTEXITCODE -ne 0 -or $releaseManagerMembership -ne "t") {
        throw "Application role cannot assume the transaction-scoped release manager role."
    }

    Write-Host "Installed JAR migrations: $migrationCount"
    Write-Host "FORCE RLS coverage (all/forced): $rlsCoverage"
    Write-Host "kovian_app role flags (super/bypass/db/role/login): $appRoleFlags"
    Write-Host "Unauthenticated access: rejected; valid desktop session: accepted; nonce replay: rejected."
    Write-Host "WINDOWS_INSTALLER_END_TO_END=SUCCESS" -ForegroundColor Green
    $verificationSucceeded = $true
}
finally {
    if ($apiProcess -and -not $apiProcess.HasExited) {
        Stop-Process -Id $apiProcess.Id -Force -ErrorAction SilentlyContinue
    }
    if ($containerCreated -and $KeepArtifactsOnFailure -and -not $verificationSucceeded) {
        Write-Warning "Disposable PostgreSQL container preserved for diagnosis: $containerName"
    } elseif ($containerCreated) {
        docker rm --force $containerName 2>$null | Out-Null
    }
    foreach ($name in $envNames) {
        [Environment]::SetEnvironmentVariable($name, $previousEnvironment[$name], "Process")
    }
    if ($KeepArtifactsOnFailure -and -not $verificationSucceeded) {
        Write-Warning "Installer verification failed. Diagnostic artifacts preserved at: $evaluationRoot"
    } else {
        Remove-Item -LiteralPath $evaluationRoot -Recurse -Force -ErrorAction SilentlyContinue
    }
}
