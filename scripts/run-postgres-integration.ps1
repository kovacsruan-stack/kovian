[CmdletBinding()]
param(
    [ValidateRange(30, 300)]
    [int]$StartupTimeoutSeconds = 120
)

$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$containerName = 'kovian-pg-it-' + [guid]::NewGuid().ToString('N').Substring(0, 10)
$listener = [System.Net.Sockets.TcpListener]::new([System.Net.IPAddress]::Loopback, 0)
$listener.Start()
$port = $listener.LocalEndpoint.Port
$listener.Stop()

$oldUrl = [Environment]::GetEnvironmentVariable('KOVIAN_TEST_DATABASE_URL', 'Process')
$oldUsername = [Environment]::GetEnvironmentVariable('KOVIAN_TEST_DATABASE_USERNAME', 'Process')
$oldPassword = [Environment]::GetEnvironmentVariable('KOVIAN_TEST_DATABASE_PASSWORD', 'Process')
$oldCi = [Environment]::GetEnvironmentVariable('CI', 'Process')
$oldUpdaterSigningKey = [Environment]::GetEnvironmentVariable('KOVIAN_UPDATER_PRIVATE_KEY', 'Process')
$containerCreated = $false

try {
    docker info --format '{{.ServerVersion}}' *> $null
    if ($LASTEXITCODE -ne 0) {
        throw 'Docker Desktop is unavailable. Start Docker and retry.'
    }

    $publish = '127.0.0.1:' + $port + ':5432'
    docker run --detach --name $containerName --label 'kovian.scope=disposable-postgres-integration' --publish $publish --env POSTGRES_DB=kovian_it --env POSTGRES_USER=kovian_it --env POSTGRES_PASSWORD=integration-only postgres:16-alpine
    if ($LASTEXITCODE -ne 0) {
        throw 'Could not create the disposable PostgreSQL container.'
    }
    $containerCreated = $true

    $ready = $false
    $attempts = [Math]::Ceiling($StartupTimeoutSeconds / 2)
    for ($i = 0; $i -lt $attempts; $i++) {
        docker exec $containerName pg_isready -h 127.0.0.1 -p 5432 -U kovian_it -d kovian_it *> $null
        if ($LASTEXITCODE -eq 0) {
            docker exec $containerName psql -h 127.0.0.1 -p 5432 -U kovian_it -d kovian_it -c "SELECT 1" *> $null
            if ($LASTEXITCODE -eq 0) {
                $ready = $true
                break
            }
        }
        Start-Sleep -Seconds 2
    }
    if (-not $ready) {
        throw "Disposable PostgreSQL did not become ready within $StartupTimeoutSeconds seconds."
    }

    # Supabase defines these platform roles globally; create equivalents only in
    # this disposable database so the production migrations are exercised unchanged.
    $bootstrapSql = @"
DO `$roles`$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN CREATE ROLE anon NOLOGIN; END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN CREATE ROLE authenticated NOLOGIN; END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'service_role') THEN CREATE ROLE service_role NOLOGIN BYPASSRLS; END IF;
END
`$roles`$;
"@
    docker exec $containerName psql -h 127.0.0.1 -p 5432 -v ON_ERROR_STOP=1 -U kovian_it -d kovian_it -c $bootstrapSql
    if ($LASTEXITCODE -ne 0) {
        throw 'Could not initialize Supabase-compatible roles in the disposable PostgreSQL database.'
    }
    $env:KOVIAN_TEST_DATABASE_URL = 'jdbc:postgresql://127.0.0.1:' + $port + '/kovian_it'
    $env:KOVIAN_TEST_DATABASE_USERNAME = 'kovian_it'
    $env:KOVIAN_TEST_DATABASE_PASSWORD = 'integration-only'
    $env:CI = 'true'

    # Use a one-run ephemeral Ed25519 key so release publication is exercised
    # end-to-end without storing or reusing any production signing secret.
    $ephemeralKeyJson = node -e "const { generateKeyPairSync } = require('node:crypto'); const { privateKey } = generateKeyPairSync('ed25519'); process.stdout.write(JSON.stringify({ key: privateKey.export({ type: 'pkcs8', format: 'pem' }).toString() }));"
    if ($LASTEXITCODE -ne 0 -or -not $ephemeralKeyJson) {
        throw 'Could not generate an ephemeral Update Center integration signing key.'
    }
    $env:KOVIAN_UPDATER_PRIVATE_KEY = ($ephemeralKeyJson | ConvertFrom-Json).key

    # Build from a disposable source copy so `clean verify` never deletes or replaces
    # the JAR used by a running local API process.
    $apiSource = Join-Path $repoRoot 'apps\api'
    $validationRoot = Join-Path $env:TEMP ('kovian-api-it-' + [guid]::NewGuid().ToString('N').Substring(0, 10))
    New-Item -ItemType Directory -Path $validationRoot -Force | Out-Null
    robocopy $apiSource $validationRoot /E /XD (Join-Path $apiSource 'target') (Join-Path $apiSource '.git') /XF '*.log' | Out-Null
    $copyExitCode = $LASTEXITCODE
    if ($copyExitCode -gt 7) {
        throw "Could not prepare isolated API verification copy (robocopy exit code $copyExitCode)."
    }

    # Keep this integration gate aligned with the explicitly approved migration scope.
    # Only V1-V41 are included; every later version stays out of the disposable copy.
    $validationMigrationPath = Join-Path $validationRoot 'src\main\resources\db\migration'
    $excludedMigrations = @(Get-ChildItem -LiteralPath $validationMigrationPath -Filter 'V*.sql' -File | Where-Object {
        $_.BaseName -match '^V([0-9]+)__' -and [int]$Matches[1] -gt 41
    })
    foreach ($migration in $excludedMigrations) {
        Remove-Item -LiteralPath $migration.FullName -Force
        Write-Host "Excluded unapproved migration from isolated test copy: $($migration.Name)"
    }

    Push-Location $validationRoot
    try {
        & cmd.exe /d /s /c ".\mvnw.cmd -B -ntp clean verify 2>&1"
        if ($LASTEXITCODE -ne 0) {
            throw "Maven verification failed with exit code $LASTEXITCODE."
        }
    }
    finally {
        Pop-Location
        if (Test-Path -LiteralPath $validationRoot) {
            Remove-Item -LiteralPath $validationRoot -Recurse -Force
        }
    }

    # Assert the new Update Center database security contract in this disposable database.
    $migrationFiles = @(Get-ChildItem -LiteralPath (Join-Path $apiSource 'src\main\resources\db\migration') -Filter 'V*.sql' -File | Where-Object {
        $_.BaseName -match '^V([0-9]+)__' -and [int]$Matches[1] -le 41
    })
    $expectedMigrationCount = $migrationFiles.Count
    $expectedLatestMigrationVersion = ($migrationFiles | ForEach-Object {
        if ($_.BaseName -match '^V([0-9]+)__') { [int]$Matches[1] }
    } | Measure-Object -Maximum).Maximum
    if ($expectedLatestMigrationVersion -ne 41) {
        throw "Approved integration scope requires migrations through V41; found V$expectedLatestMigrationVersion."
    }
    if (-not $expectedLatestMigrationVersion) {
        throw 'No versioned Flyway SQL migrations were found in the API source.'
    }

    $schemaVersion = docker exec $containerName psql -h 127.0.0.1 -p 5432 -U kovian_it -d kovian_it -Atc "SELECT version FROM flyway_schema_history WHERE success = true ORDER BY installed_rank DESC LIMIT 1"
    if ($LASTEXITCODE -ne 0 -or [int]$schemaVersion -ne $expectedLatestMigrationVersion) {
        throw "Expected latest migration version $expectedLatestMigrationVersion from source, found '$schemaVersion'."
    }

    $successfulMigrations = docker exec $containerName psql -h 127.0.0.1 -p 5432 -U kovian_it -d kovian_it -Atc "SELECT count(*) FROM flyway_schema_history WHERE success = true AND type = 'SQL' AND version IS NOT NULL"
    if ($LASTEXITCODE -ne 0 -or [int]$successfulMigrations -ne $expectedMigrationCount) {
        throw "Expected $expectedMigrationCount successful versioned SQL migrations from source, found '$successfulMigrations'."
    }

    $totalApplicationTables = docker exec $containerName psql -h 127.0.0.1 -p 5432 -U kovian_it -d kovian_it -Atc "SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace WHERE n.nspname = 'public' AND c.relkind IN ('r','p') AND c.relname <> 'flyway_schema_history'"
    $forceRlsTables = docker exec $containerName psql -h 127.0.0.1 -p 5432 -U kovian_it -d kovian_it -Atc "SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace WHERE n.nspname = 'public' AND c.relkind IN ('r','p') AND c.relname <> 'flyway_schema_history' AND c.relrowsecurity AND c.relforcerowsecurity"
    if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($totalApplicationTables) -or $totalApplicationTables -ne $forceRlsTables) {
        throw "FORCE RLS coverage mismatch: $forceRlsTables protected out of $totalApplicationTables application tables."
    }

    $tablesWithoutPolicies = docker exec $containerName psql -h 127.0.0.1 -p 5432 -U kovian_it -d kovian_it -Atc "SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace WHERE n.nspname = 'public' AND c.relkind IN ('r','p') AND c.relname <> 'flyway_schema_history' AND c.relrowsecurity AND NOT EXISTS (SELECT 1 FROM pg_policies p WHERE p.schemaname = n.nspname AND p.tablename = c.relname)"
    if ($LASTEXITCODE -ne 0 -or $tablesWithoutPolicies -ne '0') {
        throw "FORCE RLS tables without policies were detected: '$tablesWithoutPolicies'."
    }

    $appRole = docker exec $containerName psql -h 127.0.0.1 -p 5432 -U kovian_it -d kovian_it -Atc "SELECT (CASE WHEN rolsuper THEN 't' ELSE 'f' END) || '|' || (CASE WHEN rolbypassrls THEN 't' ELSE 'f' END) || '|' || (CASE WHEN rolcreatedb THEN 't' ELSE 'f' END) || '|' || (CASE WHEN rolcreaterole THEN 't' ELSE 'f' END) || '|' || (CASE WHEN rolcanlogin THEN 't' ELSE 'f' END) FROM pg_roles WHERE rolname = 'kovian_app'"
    if ($LASTEXITCODE -ne 0 -or $appRole -ne 'f|f|f|f|t') {
        throw "kovian_app is not a restricted login role: '$appRole'."
    }

    $releaseManager = docker exec $containerName psql -h 127.0.0.1 -p 5432 -U kovian_it -d kovian_it -Atc "SELECT (CASE WHEN rolsuper THEN 't' ELSE 'f' END) || '|' || (CASE WHEN rolbypassrls THEN 't' ELSE 'f' END) || '|' || (CASE WHEN rolcreatedb THEN 't' ELSE 'f' END) || '|' || (CASE WHEN rolcreaterole THEN 't' ELSE 'f' END) || '|' || (CASE WHEN rolcanlogin THEN 't' ELSE 'f' END) FROM pg_roles WHERE rolname = 'kovian_release_manager'"
    if ($LASTEXITCODE -ne 0 -or $releaseManager -ne 'f|f|f|f|f') {
        throw "kovian_release_manager is not a restricted NOLOGIN role: '$releaseManager'."
    }

    $roleMembership = docker exec $containerName psql -h 127.0.0.1 -p 5432 -U kovian_it -d kovian_it -Atc "SELECT EXISTS (SELECT 1 FROM pg_auth_members m JOIN pg_roles r ON r.oid = m.roleid JOIN pg_roles u ON u.oid = m.member WHERE r.rolname = 'kovian_release_manager' AND u.rolname = 'kovian_app')"
    if ($LASTEXITCODE -ne 0 -or $roleMembership -ne 't') {
        throw 'kovian_app is not a member of kovian_release_manager; release service cannot activate its transaction-local role.'
    }

    $rlsCount = docker exec $containerName psql -h 127.0.0.1 -p 5432 -U kovian_it -d kovian_it -Atc "SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace WHERE n.nspname = 'public' AND c.relname IN ('software_release_channels','software_releases','software_release_components','software_release_manifests','software_update_policies','software_update_installations','software_update_events') AND c.relrowsecurity AND c.relforcerowsecurity"
    if ($LASTEXITCODE -ne 0 -or $rlsCount -ne '7') {
        throw "Expected FORCE RLS on all 7 Update Center tables; found '$rlsCount'."
    }

    $publicWritePolicies = docker exec $containerName psql -h 127.0.0.1 -p 5432 -U kovian_it -d kovian_it -Atc "SELECT count(*) FROM pg_policies WHERE schemaname = 'public' AND tablename IN ('software_release_channels','software_releases','software_release_components','software_release_manifests','software_update_policies','software_update_installations','software_update_events') AND cmd IN ('ALL','INSERT','UPDATE','DELETE') AND roles @> ARRAY['public']::name[]"
    if ($LASTEXITCODE -ne 0 -or $publicWritePolicies -ne '0') {
        throw "Update Center still has public write policies: '$publicWritePolicies'."
    }

    Write-Host 'Database assertions passed: migrations V1-V41, restricted roles, role membership and FORCE RLS on 7 Update Center tables.'
    Write-Host 'KOVIAN API verification passed with disposable PostgreSQL 16; the local API JAR was not touched.'
}
finally {
    [Environment]::SetEnvironmentVariable('KOVIAN_TEST_DATABASE_URL', $oldUrl, 'Process')
    [Environment]::SetEnvironmentVariable('KOVIAN_TEST_DATABASE_USERNAME', $oldUsername, 'Process')
    [Environment]::SetEnvironmentVariable('KOVIAN_TEST_DATABASE_PASSWORD', $oldPassword, 'Process')
    [Environment]::SetEnvironmentVariable('CI', $oldCi, 'Process')
    [Environment]::SetEnvironmentVariable('KOVIAN_UPDATER_PRIVATE_KEY', $oldUpdaterSigningKey, 'Process')

    if ($containerCreated) {
        docker rm --force $containerName
        if ($LASTEXITCODE -ne 0) {
            Write-Warning "Could not remove the disposable container $containerName; remove only that named container after inspecting it."
        }
    }
}
