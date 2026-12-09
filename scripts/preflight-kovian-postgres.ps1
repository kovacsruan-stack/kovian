[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)][ValidatePattern('^[A-Za-z0-9_.-]{1,128}$')][string]$ContainerName,
    [Parameter(Mandatory = $true)][ValidatePattern('^[A-Za-z0-9_-]{1,63}$')][string]$Database,
    [Parameter(Mandatory = $true)][ValidatePattern('^[A-Za-z0-9_-]{1,63}$')][string]$Username,
    [ValidateRange(1, 41)][int]$ApprovedSchemaVersion = 41
)
$ErrorActionPreference = 'Stop'
$docker = Get-Command docker -ErrorAction Stop
$container = docker inspect --format '{{.State.Running}}' $ContainerName 2>$null
if ($LASTEXITCODE -ne 0 -or $container.Trim() -ne 'true') {
    throw "PostgreSQL container '$ContainerName' is not running."
}
$ready = docker exec $ContainerName pg_isready --username=$Username --dbname=$Database 2>$null
if ($LASTEXITCODE -ne 0) { throw 'PostgreSQL is not ready for read-only preflight.' }

function Invoke-ReadOnlySql([string]$Sql) {
    $result = docker exec $ContainerName psql --no-psqlrc --tuples-only --no-align --set=ON_ERROR_STOP=1 --username=$Username --dbname=$Database --command $Sql
    if ($LASTEXITCODE -ne 0) { throw 'Read-only PostgreSQL preflight query failed.' }
    return ,@($result | Where-Object { -not [string]::IsNullOrWhiteSpace($_) } | ForEach-Object { $_.Trim() })
}

$historyExistsRows = Invoke-ReadOnlySql "SELECT (to_regclass('public.flyway_schema_history') IS NOT NULL)::text;"
if ($historyExistsRows.Count -ne 1) { throw 'Could not determine whether Flyway history exists.' }
$historyExists = $historyExistsRows[0] -eq 'true'
if ($historyExists) {
    $schemaRows = Invoke-ReadOnlySql "SELECT COALESCE(MAX(version::integer) FILTER (WHERE success), 0) FROM public.flyway_schema_history;"
    if ($schemaRows.Count -ne 1 -or $schemaRows[0] -notmatch '^\d+$') { throw 'Could not determine the installed Flyway schema version.' }
    $schemaVersion = [int]::Parse([string]$schemaRows[0])
    $failedRows = Invoke-ReadOnlySql "SELECT count(*) FROM public.flyway_schema_history WHERE success = false;"
    $failedCount = [int]::Parse([string]$failedRows[0])
} else {
    $schemaVersion = 0
    $failedCount = 0
}
$rlsRows = Invoke-ReadOnlySql "SELECT tablename || '|' || rowsecurity::text || '|' || coalesce((SELECT c.relforcerowsecurity::text FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace WHERE n.nspname='public' AND c.relname=pt.tablename), 'false') FROM pg_tables pt WHERE schemaname='public' AND tablename <> 'flyway_schema_history' ORDER BY tablename;"
$rls = foreach ($row in $rlsRows) {
    $parts = $row.Split('|')
    [pscustomobject]@{ Table = $parts[0]; RlsEnabled = ($parts[1] -eq 'true'); ForceRls = ($parts[2] -eq 'true') }
}
$withoutRls = @($rls | Where-Object { -not $_.RlsEnabled })
$withoutForce = @($rls | Where-Object { $_.RlsEnabled -and -not $_.ForceRls })
$relationCountRows = Invoke-ReadOnlySql "SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace WHERE n.nspname = 'public' AND c.relkind IN ('r','p','v','m','S','f');"
$publicRelationCount = [int]::Parse([string]$relationCountRows[0])
$databaseEmpty = (-not $historyExists -and $publicRelationCount -eq 0)
[pscustomobject]@{
    Database = $Database
    Container = $ContainerName
    SchemaVersion = $schemaVersion
    FlywayHistoryExists = $historyExists
    DatabaseEmpty = $databaseEmpty
    PublicRelationCount = $publicRelationCount
    ApprovedSchemaVersion = $ApprovedSchemaVersion
    SchemaWithinApprovedBoundary = ($schemaVersion -le $ApprovedSchemaVersion)
    FailedMigrationCount = $failedCount
    PublicTableCount = $rls.Count
    TablesWithoutRls = @($withoutRls | ForEach-Object { $_.Table })
    TablesWithoutForceRls = @($withoutForce | ForEach-Object { $_.Table })
    ReadOnly = $true
    MigrationExecuted = $false
} | ConvertTo-Json -Depth 5
if (-not $historyExists -and -not $databaseEmpty) { throw 'Database has public tables but no Flyway history; refusing automatic initialization.' }
if ($schemaVersion -gt $ApprovedSchemaVersion) { throw "Installed schema V$schemaVersion exceeds approved V$ApprovedSchemaVersion." }
if ($failedCount -gt 0) { throw "Flyway history contains $failedCount failed migration(s)." }