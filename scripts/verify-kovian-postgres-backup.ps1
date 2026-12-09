[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)][string]$BackupPath,
    [Parameter(Mandatory = $true)][string]$ManifestPath,
    [string]$EncryptionKeyEnvVar = 'KOVIAN_BACKUP_ENCRYPTION_KEY'
)
$ErrorActionPreference = 'Stop'
if (-not (Get-Command docker -ErrorAction SilentlyContinue)) { throw 'Docker CLI is required.' }
$backup = (Resolve-Path -LiteralPath $BackupPath).Path
$manifestFile = (Resolve-Path -LiteralPath $ManifestPath).Path
$manifest = Get-Content -LiteralPath $manifestFile -Raw | ConvertFrom-Json
if ($manifest.format -ne 'postgres-custom') { throw 'Unsupported backup format.' }
if ($backup -match '\.partial$') { throw 'Refusing to verify or restore an incomplete .partial backup file.' }

$decryptedTempPath = $null
try {
    if ($backup -match '\.(aes256gcm|aes256)$') {
        $passphrase = [Environment]::GetEnvironmentVariable($EncryptionKeyEnvVar)
        if ([string]::IsNullOrWhiteSpace($passphrase) -or $passphrase.Length -lt 16) {
            throw "Decrypting encrypted backup requires environment variable $EncryptionKeyEnvVar (minimum 16 characters)."
        }
        $encBytes = [IO.File]::ReadAllBytes($backup)
        if ($encBytes.Length -le 48) {
            throw 'Encrypted backup file is corrupted or truncated (< 49 bytes).'
        }
        if ($manifest.clientSideEncryption -and $manifest.clientSideEncryption.encryptedFile -ne [IO.Path]::GetFileName($backup)) { throw 'Encrypted backup file name does not match its manifest.' }
        if ($manifest.clientSideEncryption -and $manifest.clientSideEncryption.encryptedSha256) {
            $encHash = (Get-FileHash -LiteralPath $backup -Algorithm SHA256).Hash.ToLowerInvariant()
            if ($encHash -ne $manifest.clientSideEncryption.encryptedSha256.ToLowerInvariant()) {
                throw 'Encrypted backup SHA-256 mismatch against manifest.'
            }
        }
        if ($backup -match '\.aes256gcm$' -and [Text.Encoding]::ASCII.GetString($encBytes, 0, 4) -ne 'KVN2') {
            throw 'Invalid KVN2 envelope header in .aes256gcm backup file.'
        }
        $isV2Gcm = ($encBytes.Length -gt 48 -and [Text.Encoding]::ASCII.GetString($encBytes, 0, 4) -eq 'KVN2')
        if ($isV2Gcm) {
            $aad = $encBytes[0..3]
            $salt = $encBytes[4..19]
            $nonce = $encBytes[20..31]
            $tag = $encBytes[32..47]
            $cipherBytes = $encBytes[48..($encBytes.Length - 1)]
            $kdf = [Security.Cryptography.Rfc2898DeriveBytes]::new($passphrase, $salt, 100000, [Security.Cryptography.HashAlgorithmName]::SHA256)
            try {
                $key = $kdf.GetBytes(32)
                $plainBytes = New-Object byte[] $cipherBytes.Length
                $aesGcm = [System.Security.Cryptography.AesGcm]::new($key, 16)
                try {
                    $aesGcm.Decrypt($nonce, $cipherBytes, $tag, $plainBytes, $aad)
                } finally {
                    $aesGcm.Dispose()
                }
            } finally {
                $kdf.Dispose()
            }
        } else {
            # Legacy v1 AES-256-CBC-PBKDF2-SHA256 backward compatibility
            $salt = $encBytes[0..15]
            $iv = $encBytes[16..31]
            $cipherBytes = $encBytes[32..($encBytes.Length - 1)]
            $kdf = [Security.Cryptography.Rfc2898DeriveBytes]::new($passphrase, $salt, 100000, [Security.Cryptography.HashAlgorithmName]::SHA256)
            try {
                $aes = [Security.Cryptography.Aes]::Create()
                try {
                    $aes.KeySize = 256
                    $aes.Mode = [Security.Cryptography.CipherMode]::CBC
                    $aes.Padding = [Security.Cryptography.PaddingMode]::PKCS7
                    $aes.Key = $kdf.GetBytes(32)
                    $aes.IV = $iv
                    $decryptor = $aes.CreateDecryptor()
                    try {
                        $plainBytes = $decryptor.TransformFinalBlock($cipherBytes, 0, $cipherBytes.Length)
                    } finally {
                        $decryptor.Dispose()
                    }
                } finally {
                    $aes.Dispose()
                }
            } finally {
                $kdf.Dispose()
            }
        }
        $decryptedTempPath = Join-Path ([IO.Path]::GetTempPath()) ('kovian-decrypted-' + [guid]::NewGuid().ToString('N') + '.dump')
        [IO.File]::WriteAllBytes($decryptedTempPath, $plainBytes)
        $backup = $decryptedTempPath
    } else {
        if ($manifest.file -ne [IO.Path]::GetFileName($backup)) { throw 'Backup file name does not match its manifest.' }
    }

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
        docker exec $name pg_isready -h 127.0.0.1 --username=postgres --dbname=postgres *> $null
        if ($LASTEXITCODE -eq 0) {
            docker exec $name psql -h 127.0.0.1 --username=postgres --dbname=postgres --command 'SELECT 1' *> $null
            if ($LASTEXITCODE -eq 0) { $ready = $true; break }
        }
        Start-Sleep -Seconds 2
    }
    if (-not $ready) { throw 'Isolated PostgreSQL did not become ready.' }
    docker exec $name psql -h 127.0.0.1 -v ON_ERROR_STOP=1 --username=postgres --dbname=postgres --command "DO `$roles`$ BEGIN IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN CREATE ROLE anon NOLOGIN; END IF; IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN CREATE ROLE authenticated NOLOGIN; END IF; IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'service_role') THEN CREATE ROLE service_role NOLOGIN BYPASSRLS; END IF; END `$roles`$;" *> $null
    docker exec $name createdb -h 127.0.0.1 --username=postgres restore_verify
    if ($LASTEXITCODE -ne 0) { throw 'Could not create isolated restore database.' }
    docker cp $backup "${name}:/tmp/kovian-backup.dump" | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Could not copy backup into isolated container.' }
    docker exec $name pg_restore --username=postgres --dbname=restore_verify --no-owner --no-acl --exit-on-error --single-transaction /tmp/kovian-backup.dump
    if ($LASTEXITCODE -ne 0) { throw 'pg_restore failed; backup is not restore-verified.' }
    $version = docker exec $name psql --username=postgres --dbname=restore_verify --tuples-only --no-align --command 'SELECT version FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 1' 2>$null
    if ($LASTEXITCODE -ne 0 -or -not $version) { throw 'Restored database is missing Flyway schema history; refusing to mark it verified.' }
    if ($manifest.PSObject.Properties['schemaVersion'] -and $manifest.schemaVersion -ne 'unknown' -and $version.Trim() -ne $manifest.schemaVersion) {
        throw "Restored Flyway schema version ($($version.Trim())) does not match manifest schemaVersion ($($manifest.schemaVersion))."
    }
    $tenantCount = docker exec $name psql --username=postgres --dbname=restore_verify --tuples-only --no-align --command 'SELECT count(*) FROM tenants'
    if ($LASTEXITCODE -ne 0) { throw 'Restored database integrity query failed.' }
    $manifest.verifiedRestore = $true
    Add-Member -InputObject $manifest -NotePropertyName verifiedRestoreFlywayVersion -NotePropertyValue ($version.Trim()) -Force
    Add-Member -InputObject $manifest -NotePropertyName verifiedRestoreAtUtc -NotePropertyValue ([DateTime]::UtcNow.ToString('o')) -Force
    $manifestTempPath = "$manifestFile.verified.partial"
    [IO.File]::WriteAllText($manifestTempPath, ($manifest | ConvertTo-Json -Depth 8), [Text.UTF8Encoding]::new($false))
    Move-Item -LiteralPath $manifestTempPath -Destination $manifestFile -Force
    [pscustomobject]@{ RestoreVerified = $true; FlywayVersion = $version.Trim(); TenantRows = $tenantCount.Trim(); SHA256 = $actualHash; TemporaryContainer = $name; Manifest = $manifestFile }
} finally {
    if ($started) { docker rm --force $name | Out-Null }
    Write-Output 'Only the isolated restore-verification container was removed. Source container and backup remain untouched.'
}
} finally {
    if ($decryptedTempPath -and (Test-Path -LiteralPath $decryptedTempPath)) {
        Remove-Item -LiteralPath $decryptedTempPath -Force -ErrorAction SilentlyContinue
    }
}
