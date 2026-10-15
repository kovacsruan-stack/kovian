[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)][string]$BackupPath,
    [Parameter(Mandatory = $true)][string]$ManifestPath
)
$ErrorActionPreference = 'Stop'
if (-not (Get-Command docker -ErrorAction SilentlyContinue)) { throw 'Docker CLI is required.' }
$backup = (Resolve-Path -LiteralPath $BackupPath).Path
$manifestFile = (Resolve-Path -LiteralPath $ManifestPath).Path
$manifest = Get-Content -LiteralPath $manifestFile -Raw | ConvertFrom-Json
if ($manifest.format -ne 'postgres-custom') { throw 'Unsupported backup format.' }
if ($manifest.file -ne [IO.Path]::GetFileName($backup)) { throw 'Backup file name does not match its manifest.' }
$actualHash = (Get-FileHash -LiteralPath $backup -Algorithm SHA256).Hash.ToLowerInvariant()
if ($actualHash -ne $manifest.sha256.ToLowerInvariant()) { throw 'SHA-256 mismatch; backup may be corrupt or replaced.' }
if ((Get-Item $backup).Length -ne [long]$manifest.bytes) { throw 'Backup byte count does not match its manifest.' }

$name = 'kovian-restore-verify-' + [guid]::NewGuid().ToString('N').Substring(0, 12)
$password = 'VerifyOnly-' + [guid]::NewGuid().ToString('N')
$started = $false
try {
    docker run --detach --name $name --env "POSTGRES_PASSWORD=$password" postgres:16-alpine | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Could not start isolated restore-verification database.' }
    $started = $true
    $ready = $false
    for ($i = 0; $i -lt 45; $i++) {
        docker exec $name pg_isready --username=postgres --dbname=postgres *> $null
        if ($LASTEXITCODE -eq 0) { $ready = $true; break }
        Start-Sleep -Seconds 2
    }
    if (-not $ready) { throw 'Isolated PostgreSQL did not become ready.' }
    docker exec $name createdb --username=postgres restore_verify
    if ($LASTEXITCODE -ne 0) { throw 'Could not create isolated restore database.' }
    docker cp $backup "${name}:/tmp/kovian-backup.dump" | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Could not copy backup into isolated container.' }
    docker exec $name pg_restore --username=postgres --dbname=restore_verify --no-owner --no-acl --exit-on-error --single-transaction /tmp/kovian-backup.dump
    if ($LASTEXITCODE -ne 0) { throw 'pg_restore failed; backup is not restore-verified.' }
    $version = docker exec $name psql --username=postgres --dbname=restore_verify --tuples-only --no-align --command 'SELECT version FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 1' 2>$null
    if ($LASTEXITCODE -ne 0 -or -not $version) { throw 'Restored database is missing Flyway schema history; refusing to mark it verified.' }
    $tenantCount = docker exec $name psql --username=postgres --dbname=restore_verify --tuples-only --no-align --command 'SELECT count(*) FROM tenants'
    if ($LASTEXITCODE -ne 0) { throw 'Restored database integrity query failed.' }
    [pscustomobject]@{ RestoreVerified = $true; FlywayVersion = $version.Trim(); TenantRows = $tenantCount.Trim(); SHA256 = $actualHash; TemporaryContainer = $name }
} finally {
    if ($started) { docker rm --force $name | Out-Null }
    Write-Output 'Only the isolated restore-verification container was removed. Source container and backup remain untouched.'
}
