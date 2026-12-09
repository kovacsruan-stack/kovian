[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$installRoot = Join-Path $env:LOCALAPPDATA 'Programs\KOVIAN\_up_\artifacts\private-install'
$targetJar = Join-Path $installRoot 'kovian-api-0.1.0-SNAPSHOT.jar'
$hotfixJar = Join-Path $repoRoot 'artifacts\private-install-hotfix\kovian-api-0.1.0-SNAPSHOT-first-access-hotfix.jar'
$expectedOriginalSha256 = 'D205E6A5502D8907BA2FBD57B411B04D19A48D2DEC810FB271AEAF8453812150'
$expectedHotfixSha256 = 'F9F2A2713EE8B1399D8262E5975763A5D52E40C32B01240033CB9CA807B28B45'

if (-not (Test-Path -LiteralPath $targetJar -PathType Leaf)) { throw 'Installed KOVIAN API JAR was not found.' }
if (-not (Test-Path -LiteralPath $hotfixJar -PathType Leaf)) { throw 'The verified first-access hotfix JAR was not found in the repository artifacts directory.' }

$activeProcesses = @(Get-CimInstance Win32_Process | Where-Object {
    $_.Name -eq 'kovian-desktop.exe' -or
    ($_.Name -match '^java(w)?\.exe$' -and $_.CommandLine -like '*kovian-api-0.1.0-SNAPSHOT.jar*')
})
if ($activeProcesses.Count -gt 0) {
    throw 'KOVIAN is still running. Close the desktop application completely and rerun this script; no files were changed.'
}

$actualOriginal = (Get-FileHash -LiteralPath $targetJar -Algorithm SHA256).Hash.ToUpperInvariant()
if ($actualOriginal -ne $expectedOriginalSha256) {
    throw 'Installed JAR checksum differs from the audited baseline. Refusing to replace an unexpected version.'
}
$actualHotfix = (Get-FileHash -LiteralPath $hotfixJar -Algorithm SHA256).Hash.ToUpperInvariant()
if ($actualHotfix -ne $expectedHotfixSha256) {
    throw 'Hotfix checksum verification failed. No installed files were changed.'
}

$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$backupJar = "$targetJar.pre-first-access-hotfix.$stamp.bak"
$temporaryJar = "$targetJar.$stamp.partial"
$targetMoved = $false

try {
    Copy-Item -LiteralPath $hotfixJar -Destination $temporaryJar
    $temporaryHash = (Get-FileHash -LiteralPath $temporaryJar -Algorithm SHA256).Hash.ToUpperInvariant()
    if ($temporaryHash -ne $expectedHotfixSha256) { throw 'Temporary copy checksum mismatch.' }

    Move-Item -LiteralPath $targetJar -Destination $backupJar
    $targetMoved = $true
    Move-Item -LiteralPath $temporaryJar -Destination $targetJar

    $installedHash = (Get-FileHash -LiteralPath $targetJar -Algorithm SHA256).Hash.ToUpperInvariant()
    if ($installedHash -ne $expectedHotfixSha256) { throw 'Installed hotfix checksum mismatch.' }

    Write-Output 'KOVIAN first-access hotfix installed successfully.'
    Write-Output "Backup: $backupJar"
    Write-Output "SHA-256: $installedHash"
    Write-Output 'Database migrations were not changed by this patch; installed migration resources remain at V38.'
}
catch {
    if ($targetMoved -and (Test-Path -LiteralPath $backupJar)) {
        if (Test-Path -LiteralPath $targetJar) {
            $failedJar = "$targetJar.failed.$stamp"
            Move-Item -LiteralPath $targetJar -Destination $failedJar
        }
        Move-Item -LiteralPath $backupJar -Destination $targetJar
    }
    throw
}
finally {
    if (Test-Path -LiteralPath $temporaryJar) { Remove-Item -LiteralPath $temporaryJar -Force }
}
