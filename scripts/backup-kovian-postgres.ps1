[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)][ValidatePattern('^[a-zA-Z0-9][a-zA-Z0-9_.-]{0,127}$')][string]$ContainerName,
    [Parameter(Mandatory = $true)][ValidatePattern('^[a-zA-Z0-9_][a-zA-Z0-9_-]{0,62}$')][string]$Database,
    [Parameter(Mandatory = $true)][ValidatePattern('^[a-zA-Z0-9_][a-zA-Z0-9_-]{0,62}$')][string]$Username,
    [Parameter(Mandatory = $true)][string]$OutputDirectory,
    [ValidateRange(1, 3650)][int]$RetentionDays = 30,
    [string]$EncryptedCloudOutputDirectory = '',
    [string]$EncryptionKeyEnvVar = 'KOVIAN_BACKUP_ENCRYPTION_KEY'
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

$schemaVersionRaw = docker exec $ContainerName psql --username=$Username --dbname=$Database --tuples-only --no-align --command 'SELECT version FROM flyway_schema_history WHERE success = true ORDER BY installed_rank DESC LIMIT 1' 2>$null
$schemaVersion = if ($LASTEXITCODE -eq 0 -and $schemaVersionRaw) { $schemaVersionRaw.Trim() } else { 'unknown' }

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

    $encryptedFileName = $null
    $encryptedHash = $null
    $encryptedPartialPath = $null
    if (-not [string]::IsNullOrWhiteSpace($EncryptedCloudOutputDirectory)) {
        $passphrase = [Environment]::GetEnvironmentVariable($EncryptionKeyEnvVar)
        if ([string]::IsNullOrWhiteSpace($passphrase) -or $passphrase.Length -lt 16) {
            throw "Client-side cloud backup encryption requires environment variable $EncryptionKeyEnvVar (minimum 16 characters)."
        }
        $null = New-Item -ItemType Directory -Force -Path $EncryptedCloudOutputDirectory
        $cloudDir = [IO.Path]::GetFullPath($EncryptedCloudOutputDirectory)
        $encryptedPath = Join-Path $cloudDir "$baseName.dump.aes256gcm"
        $encryptedPartialPath = "$encryptedPath.partial"
        $magicHeader = [Text.Encoding]::ASCII.GetBytes('KVN2')
        $salt = New-Object byte[] 16
        $nonce = New-Object byte[] 12
        $tag = New-Object byte[] 16
        $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
        $rng.GetBytes($salt)
        $rng.GetBytes($nonce)
        $kdf = [Security.Cryptography.Rfc2898DeriveBytes]::new($passphrase, $salt, 100000, [Security.Cryptography.HashAlgorithmName]::SHA256)
        try {
            $derivedKey = $kdf.GetBytes(32)
            $plainBytes = [IO.File]::ReadAllBytes($finalPath)
            $cipherBytes = New-Object byte[] $plainBytes.Length
            $aesGcm = [System.Security.Cryptography.AesGcm]::new($derivedKey, 16)
            try {
                $aesGcm.Encrypt($nonce, $plainBytes, $cipherBytes, $tag, $magicHeader)
            } finally {
                $aesGcm.Dispose()
            }
            $outStream = [IO.File]::Create($encryptedPartialPath)
            try {
                $outStream.Write($magicHeader, 0, $magicHeader.Length)
                $outStream.Write($salt, 0, $salt.Length)
                $outStream.Write($nonce, 0, $nonce.Length)
                $outStream.Write($tag, 0, $tag.Length)
                $outStream.Write($cipherBytes, 0, $cipherBytes.Length)
            } finally {
                $outStream.Dispose()
            }
            if ((Get-Item -LiteralPath $encryptedPartialPath).Length -le 48) {
                throw 'Encrypted backup output is unexpectedly truncated; refusing to publish it.'
            }
            Move-Item -LiteralPath $encryptedPartialPath -Destination $encryptedPath -Force
        } finally {
            $kdf.Dispose()
        }
        $encryptedFileName = [IO.Path]::GetFileName($encryptedPath)
        $encryptedHash = (Get-FileHash -LiteralPath $encryptedPath -Algorithm SHA256).Hash.ToLowerInvariant()
    }

    $manifest = [ordered]@{
        format = 'postgres-custom'; database = $Database; container = $ContainerName
        schemaVersion = $schemaVersion
        createdAtUtc = [DateTime]::UtcNow.ToString('o'); file = [IO.Path]::GetFileName($finalPath)
        bytes = (Get-Item $finalPath).Length; sha256 = $hash; verifiedRestore = $false
        clientSideEncryption = [ordered]@{
            enabled = ($null -ne $encryptedFileName)
            algorithm = 'AES-256-GCM-PBKDF2-SHA256'
            envelopeVersion = 'KVN2'
            nonceBytes = 12
            tagBytes = 16
            legacyCompatibleAlgorithm = 'AES-256-CBC-PBKDF2-SHA256'
            encryptedFile = $encryptedFileName
            encryptedSha256 = $encryptedHash
            encryptedBytes = if ($encryptedFileName) { (Get-Item -LiteralPath $encryptedPath).Length } else { 0 }
        }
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
    [pscustomobject]@{
        Backup = $finalPath
        Manifest = $manifestPath
        SchemaVersion = $schemaVersion
        Bytes = $manifest.bytes
        SHA256 = $hash
        EncryptedCloudCopy = $encryptedFileName
        RestoreVerified = $false
    }
} catch {
    if (Test-Path -LiteralPath $partialPath) { Remove-Item -LiteralPath $partialPath -Force -ErrorAction SilentlyContinue }
    if ($encryptedPartialPath -and (Test-Path -LiteralPath $encryptedPartialPath)) { Remove-Item -LiteralPath $encryptedPartialPath -Force -ErrorAction SilentlyContinue }
    throw
} finally {
    $process.Dispose()
}
