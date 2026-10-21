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
        docker exec $containerName pg_isready -U kovian_it -d kovian_it *> $null
        if ($LASTEXITCODE -eq 0) {
            $ready = $true
            break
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
    docker exec $containerName psql -v ON_ERROR_STOP=1 -U kovian_it -d kovian_it -c $bootstrapSql
    if ($LASTEXITCODE -ne 0) {
        throw 'Could not initialize Supabase-compatible roles in the disposable PostgreSQL database.'
    }
    $env:KOVIAN_TEST_DATABASE_URL = 'jdbc:postgresql://127.0.0.1:' + $port + '/kovian_it'
    $env:KOVIAN_TEST_DATABASE_USERNAME = 'kovian_it'
    $env:KOVIAN_TEST_DATABASE_PASSWORD = 'integration-only'
    $env:CI = 'true'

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

    Push-Location $validationRoot
    try {
        & .\mvnw.cmd -B -ntp clean verify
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

    Write-Host 'KOVIAN API verification passed with disposable PostgreSQL 16; the local API JAR was not touched.'
}
finally {
    [Environment]::SetEnvironmentVariable('KOVIAN_TEST_DATABASE_URL', $oldUrl, 'Process')
    [Environment]::SetEnvironmentVariable('KOVIAN_TEST_DATABASE_USERNAME', $oldUsername, 'Process')
    [Environment]::SetEnvironmentVariable('KOVIAN_TEST_DATABASE_PASSWORD', $oldPassword, 'Process')
    [Environment]::SetEnvironmentVariable('CI', $oldCi, 'Process')

    if ($containerCreated) {
        docker rm --force $containerName
        if ($LASTEXITCODE -ne 0) {
            Write-Warning "Could not remove the disposable container $containerName; remove only that named container after inspecting it."
        }
    }
}
