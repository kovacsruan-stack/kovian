[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)][ValidatePattern('^[a-zA-Z0-9][a-zA-Z0-9_.-]{0,127}$')][string]$ContainerName,
    [Parameter(Mandatory = $true)][ValidatePattern('^[a-zA-Z0-9_][a-zA-Z0-9_-]{0,62}$')][string]$Database,
    [Parameter(Mandatory = $true)][ValidatePattern('^[a-zA-Z0-9_][a-zA-Z0-9_-]{0,62}$')][string]$Username,
    [Parameter(Mandatory = $true)][string]$OutputDirectory,
    [ValidateRange(1, 3650)][int]$RetentionDays = 30
)
$ErrorActionPreference = 'Stop'

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) { throw 'Docker CLI is required.' }
$container = docker inspect --format '{{.State.Running}}' $ContainerName 2>$null
if ($LASTEXITCODE -ne 0 -or $container -ne 'true') { throw 'The named PostgreSQL container is not running; no backup was written.' }
$null = New-Item -ItemType Directory -Force -Path $OutputDirectory
$directory = [IO.Path]::GetFullPath($OutputDirectory)
$stamp = [DateTime]::UtcNow.ToString('yyyyMMddTHHmmssZ')
$baseName = "kovian-postgres-$stamp"
$partialPath = Join-Path $directory "$baseName.dump.partial"
$finalPath = Join-Path $directory "$baseName.dump"
$manifestPath = Join-Path $directory "$baseName.manifest.json"

$startInfo = [Diagnostics.ProcessStartInfo]::new()
$startInfo.FileName = (Get-Command docker).Source
$startInfo.Arguments = "exec $ContainerName pg_dump --username=$Username --dbname=$Database --format=custom --no-owner --no-acl"
$startInfo.UseShellExecute = $false
$startInfo.RedirectStandardOutput = $true
$startInfo.RedirectStandardError = $true
$process = [Diagnostics.Process]::new()
$process.StartInfo = $startInfo
$null = $process.Start()
$errorTask = $process.StandardError.ReadToEndAsync()
try {
    $stream = [IO.File]::Create($partialPath)
    try { $process.StandardOutput.BaseStream.CopyTo($stream) } finally { $stream.Dispose() }
    $process.WaitForExit()
    $stderr = $errorTask.GetAwaiter().GetResult()
    if ($process.ExitCode -ne 0) { throw "pg_dump failed with exit code $($process.ExitCode): $stderr" }
    if ((Get-Item $partialPath).Length -lt 128) { throw 'Backup output is unexpectedly small; refusing to publish it.' }
    Move-Item -LiteralPath $partialPath -Destination $finalPath
    $hash = (Get-FileHash -LiteralPath $finalPath -Algorithm SHA256).Hash.ToLowerInvariant()
    $manifest = [ordered]@{
        format = 'postgres-custom'; database = $Database; container = $ContainerName
        createdAtUtc = [DateTime]::UtcNow.ToString('o'); file = [IO.Path]::GetFileName($finalPath)
        bytes = (Get-Item $finalPath).Length; sha256 = $hash; verifiedRestore = $false
        note = 'Restore verification is a separate operation; store this backup in encrypted, access-controlled storage.'
    }
    $json = $manifest | ConvertTo-Json -Depth 4
    $manifestTemp = "$manifestPath.partial"
    [IO.File]::WriteAllText($manifestTemp, $json, [Text.UTF8Encoding]::new($false))
    Move-Item -LiteralPath $manifestTemp -Destination $manifestPath

    $cutoff = [DateTime]::UtcNow.AddDays(-$RetentionDays)
    Get-ChildItem -LiteralPath $directory -File -Filter 'kovian-postgres-*.dump' |
        Where-Object { $_.LastWriteTimeUtc -lt $cutoff -and $_.Name -match '^kovian-postgres-\d{8}T\d{6}Z\.dump$' } |
        ForEach-Object {
            $oldManifest = Join-Path $directory ($_.BaseName + '.manifest.json')
            Remove-Item -LiteralPath $_.FullName -Force
            if (Test-Path -LiteralPath $oldManifest) { Remove-Item -LiteralPath $oldManifest -Force }
        }
    [pscustomobject]@{ Backup = $finalPath; Manifest = $manifestPath; Bytes = $manifest.bytes; SHA256 = $hash; RestoreVerified = $false }
} catch {
    if (Test-Path -LiteralPath $partialPath) { Remove-Item -LiteralPath $partialPath -Force -ErrorAction SilentlyContinue }
    throw
} finally {
    $process.Dispose()
}
