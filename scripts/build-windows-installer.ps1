<#
.SYNOPSIS
    Script oficial de compilação determinística do instalador Windows do KOVIAN 2.0 (MSI e NSIS).
.DESCRIPTION
    Executa a preparação da toolchain (Rust, MSVC winsysroot, WiX, NSIS), compila o backend Spring Boot,
    compila o frontend React/Vite, gera os binários Tauri 2 e empacota os instaladores finais em artifacts/installers/.
#>
[CmdletBinding()]
param(
    [ValidateSet("ALL", "MSI", "NSIS")]
    [string]$BundleType = "ALL",
    [ValidateSet("PRIVATE_FIRST_INSTALL", "AUTO_UPDATE", "PRIVATE_LOCAL_AUTO_UPDATE")]
    [string]$Profile = "PRIVATE_FIRST_INSTALL",
    [ValidateSet("BETA", "STABLE", "PREVIEW")]
    [string]$Channel = "BETA",
    [switch]$SkipBackendVerify
)

$ErrorActionPreference = "Stop"
$decryptedBytes = $null

$repoRoot = Split-Path -Parent $PSScriptRoot
$toolsDir = Join-Path $env:LOCALAPPDATA "Programs\KovianBuildTools"
$binDir = Join-Path $toolsDir "bin"
$cargoBin = Join-Path $env:USERPROFILE ".cargo\bin"
$msvcRoot = Join-Path $toolsDir "winsysroot\VC\Tools\MSVC"
$sdkRoot = Join-Path $toolsDir "winsysroot\Windows Kits\10\lib"

if (-not (Test-Path -LiteralPath $binDir -PathType Container)) {
    throw "KOVIAN build tools not found: '$binDir'. Run scripts/setup-windows-tauri-toolchain.ps1 first."
}
$msvcVersion = Get-ChildItem -LiteralPath $msvcRoot -Directory -ErrorAction Stop |
    Sort-Object { try { [version]$_.Name } catch { [version]"0.0" } } -Descending |
    Select-Object -First 1
$sdkVersion = Get-ChildItem -LiteralPath $sdkRoot -Directory -ErrorAction Stop |
    Sort-Object Name -Descending |
    Select-Object -First 1
if (-not $msvcVersion -or -not $sdkVersion) {
    throw "MSVC/Windows SDK libraries were not found under '$toolsDir\winsysroot'."
}

$msvcLib = Join-Path $msvcVersion.FullName "lib\x64"
$ucrtLib = Join-Path $sdkVersion.FullName "ucrt\x64"
$umLib = Join-Path $sdkVersion.FullName "um\x64"
foreach ($libraryPath in @($msvcLib, $ucrtLib, $umLib)) {
    if (-not (Test-Path -LiteralPath $libraryPath -PathType Container)) {
        throw "Required Windows linker library directory is missing: '$libraryPath'."
    }
}

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "  KOVIAN 2.0 - WINDOWS INSTALLER BUILD (MSI / NSIS)       " -ForegroundColor Cyan
Write-Host "  Profile: $Profile | Channel: $Channel" -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

# 1. Configure the local toolchain without assuming a fixed Windows username or checkout path.
$env:PATH = "$binDir;$cargoBin;$toolsDir\nsis;$toolsDir\wix;$env:PATH"
$env:LIB = "$msvcLib;$ucrtLib;$umLib"
$env:RUSTFLAGS = "-C linker=rust-lld"
$env:CXX = Join-Path $binDir "clang++.cmd"
$env:CC = Join-Path $binDir "clang.cmd"
$env:AR = Join-Path $binDir "ar.cmd"
$env:RC = Join-Path $binDir "rc.cmd"
$env:RC_x86_64_pc_windows_msvc = $env:RC
$env:CC_x86_64_pc_windows_msvc = $env:CC
$env:CXX_x86_64_pc_windows_msvc = $env:CXX
$env:AR_x86_64_pc_windows_msvc = $env:AR
$env:CFLAGS_x86_64_pc_windows_msvc = "-fno-sanitize=all -fno-stack-protector"

# 2. Compilar backend Spring Boot
$jarSrc = Join-Path $repoRoot "apps\api\target\kovian-api-0.1.0-SNAPSHOT.jar"
$jarArtifact = Join-Path $repoRoot "artifacts\private-install\kovian-api-0.1.0-SNAPSHOT.jar"

if ($SkipBackendVerify -and ((Test-Path -LiteralPath $jarSrc -PathType Leaf) -or (Test-Path -LiteralPath $jarArtifact -PathType Leaf))) {
    Write-Host "`n[1/4] Backend Spring Boot já validado anteriormente (-SkipBackendVerify ativo)." -ForegroundColor Green
    if (-not (Test-Path -LiteralPath $jarSrc -PathType Leaf) -and (Test-Path -LiteralPath $jarArtifact -PathType Leaf)) {
        New-Item -ItemType Directory -Force -Path (Split-Path -Parent $jarSrc) | Out-Null
        Copy-Item -LiteralPath $jarArtifact -Destination $jarSrc -Force
    }
} else {
    Write-Host "`n[1/4] Validando Backend Spring Boot (Maven verify)..." -ForegroundColor Yellow
    Set-Location "$repoRoot\apps\api"
    .\mvnw.cmd -B clean verify
    if ($LASTEXITCODE -ne 0) { throw "Falha nos testes/verificação do Backend Spring Boot." }
}

if (-not (Test-Path -LiteralPath $jarSrc -PathType Leaf)) {
    throw "Spring Boot executable JAR was not generated: '$jarSrc'."
}
New-Item -ItemType Directory -Force -Path (Split-Path -Parent $jarArtifact) | Out-Null
Copy-Item -LiteralPath $jarSrc -Destination $jarArtifact -Force
Write-Host "JAR backend gerado com sucesso: $jarSrc" -ForegroundColor Green

# 2.1 Resolver chave privada Minisign para assinatura local se necessário
if ($Profile -eq "PRIVATE_LOCAL_AUTO_UPDATE") {
    if (-not $env:TAURI_SIGNING_PRIVATE_KEY -or [string]::IsNullOrWhiteSpace($env:TAURI_SIGNING_PRIVATE_KEY)) {
        $dpapiPath = Join-Path $env:LOCALAPPDATA "KOVIAN\secrets\tauri-updater.private.key.dpapi"
        if (-not (Test-Path -LiteralPath $dpapiPath -PathType Leaf)) {
            throw "Chave privada DPAPI não encontrada em: '$dpapiPath'. O perfil PRIVATE_LOCAL_AUTO_UPDATE exige a chave para assinatura."
        }
        Add-Type -AssemblyName System.Security
        $encryptedBytes = [System.IO.File]::ReadAllBytes($dpapiPath)
        $decryptedBytes = [System.Security.Cryptography.ProtectedData]::Unprotect(
            $encryptedBytes,
            $null,
            [System.Security.Cryptography.DataProtectionScope]::CurrentUser
        )
        $env:TAURI_SIGNING_PRIVATE_KEY = [System.Text.Encoding]::UTF8.GetString($decryptedBytes)
        Write-Host "Chave privada Minisign recuperada via DPAPI com sucesso." -ForegroundColor Green
    }
    if (-not $env:KOVIAN_UPDATER_PUBLIC_KEY) {
        $pubPath = Join-Path $env:LOCALAPPDATA "KOVIAN\secrets\tauri-updater.private.key.pub"
        if (Test-Path $pubPath) {
            $env:KOVIAN_UPDATER_PUBLIC_KEY = (Get-Content $pubPath -Raw).Trim()
        }
    }
    if (-not $env:KOVIAN_UPDATER_ENDPOINT) {
        $env:KOVIAN_UPDATER_ENDPOINT = "http://127.0.0.1:18741/api/updates/tauri/{{target}}/{{current_version}}/latest.json?channel=$($Channel.ToLowerInvariant())"
    }
}

try {
# 3. Compilar frontend React/Vite
Write-Host "`n[2/4] Validando Frontend React/Vite (npm run check: build + testes)..." -ForegroundColor Yellow
Set-Location $repoRoot
npm run check
if ($LASTEXITCODE -ne 0) { throw "Falha no build/testes do Frontend." }
node scripts\configure-tauri-build.mjs --profile $Profile --channel $Channel
if ($LASTEXITCODE -ne 0) { throw "Falha ao gerar a configuração Tauri para o perfil $Profile." }
$configFile = switch ($Profile) {
    "AUTO_UPDATE"               { "src-tauri/tauri.auto-update.json" }
    "PRIVATE_LOCAL_AUTO_UPDATE" { "src-tauri/tauri.local-auto-update.json" }
    default                     { "src-tauri/tauri.private-first-install.json" }
}
if (-not (Test-Path -LiteralPath (Join-Path $repoRoot $configFile) -PathType Leaf)) { throw "Tauri profile configuration was not generated: $configFile" }
$tauriBuildConfig = Get-Content -LiteralPath (Join-Path $repoRoot $configFile) -Raw | ConvertFrom-Json
$appVersion = [string]$tauriBuildConfig.version
if ($appVersion -notmatch "^\d+\.\d+\.\d+(?:-[0-9A-Za-z.-]+)?$") { throw "Invalid Tauri application version: '$appVersion'." }
$cargoVersion = [regex]::Match((Get-Content -LiteralPath "$repoRoot\src-tauri\Cargo.toml" -Raw), '(?m)^version\s*=\s*"([^"]+)"').Groups[1].Value
if ($cargoVersion -ne $appVersion) { throw "Version mismatch: Tauri config=$appVersion, Cargo.toml=$cargoVersion." }
$packageVersion = [regex]::Match((Get-Content -LiteralPath "$repoRoot\package.json" -Raw), '"version"\s*:\s*"([^"]+)"').Groups[1].Value
if ($packageVersion -ne $appVersion) { throw "Version mismatch: Tauri config=$appVersion, package.json=$packageVersion." }
if ($Profile -eq "PRIVATE_FIRST_INSTALL") {
    node scripts\validate-updater-config.mjs
    if ($LASTEXITCODE -ne 0) { throw "A configuração PRIVATE_FIRST_INSTALL do updater não passou na validação." }
} elseif ($Profile -eq "PRIVATE_LOCAL_AUTO_UPDATE") {
    node scripts\validate-updater-config.mjs --profile PRIVATE_LOCAL_AUTO_UPDATE
    if ($LASTEXITCODE -ne 0) { throw "A configuração PRIVATE_LOCAL_AUTO_UPDATE não passou nos gates criptográficos." }
} else {
    node scripts\validate-updater-config.mjs --check-release
    if ($LASTEXITCODE -ne 0) { throw "A configuração AUTO_UPDATE não passou nos gates criptográficos de release." }
}
$env:KOVIAN_UPDATER_CHANNEL = $Channel
if ($Profile -eq "PRIVATE_FIRST_INSTALL") {
    Remove-Item Env:KOVIAN_UPDATER_ENDPOINT -ErrorAction SilentlyContinue
    Remove-Item Env:KOVIAN_UPDATER_PUBLIC_KEY -ErrorAction SilentlyContinue
} elseif ($Profile -eq "PRIVATE_LOCAL_AUTO_UPDATE") {
    if (-not $env:KOVIAN_UPDATER_PUBLIC_KEY) {
        $pubPath = Join-Path $env:LOCALAPPDATA "KOVIAN\secrets\tauri-updater.private.key.pub"
        if (Test-Path $pubPath) {
            $env:KOVIAN_UPDATER_PUBLIC_KEY = (Get-Content $pubPath -Raw).Trim()
        }
    }
    if (-not $env:KOVIAN_UPDATER_ENDPOINT) {
        $env:KOVIAN_UPDATER_ENDPOINT = "http://127.0.0.1:18741/api/updates/tauri/{{target}}/{{current_version}}/latest.json?channel=$($Channel.ToLowerInvariant())"
    }
}

$cargo = Join-Path $cargoBin "cargo.exe"
& $cargo fmt --manifest-path "$repoRoot\src-tauri\Cargo.toml" -- --check
if ($LASTEXITCODE -ne 0) { throw "Rust formatting validation failed." }
& $cargo check --locked --manifest-path "$repoRoot\src-tauri\Cargo.toml"
if ($LASTEXITCODE -ne 0) { throw "Rust desktop source validation failed." }

Write-Host "Frontend, Node, Rust source e configuração de instalação privada validados. Testes unitários Rust são gate obrigatório no CI Windows." -ForegroundColor Green

# 4. Executar empacotamento Tauri 2
Write-Host "`n[3/4] Empacotando instalador nativo com Tauri CLI..." -ForegroundColor Yellow
$runtimeRoot = Join-Path $repoRoot "artifacts\private-install\runtime\java-runtime"
$runtimeJava = Join-Path $runtimeRoot "bin\java.exe"
if (-not (Test-Path -LiteralPath $runtimeJava -PathType Leaf)) {
    $jlinkCandidates = @()
    if ($env:JAVA_HOME) {
        $jlinkCandidates += Join-Path $env:JAVA_HOME "bin\jlink.exe"
    }
    $jlinkCommand = Get-Command "jlink.exe" -ErrorAction SilentlyContinue
    if ($jlinkCommand) {
        $jlinkCandidates += $jlinkCommand.Source
    }
    $jlinkPath = $jlinkCandidates | Where-Object { Test-Path -LiteralPath $_ -PathType Leaf } | Select-Object -First 1
    if (-not $jlinkPath) {
        throw "JDK 21 jlink.exe not found. Set JAVA_HOME to a Java 21 JDK before building the private desktop installer."
    }

    $jlinkVersion = (& $jlinkPath --version 2>&1 | Out-String).Trim()
    if ($jlinkVersion -notmatch "^21(?:\.|$)") {
        throw "The bundled runtime must be generated by JDK 21; found jlink version '$jlinkVersion'."
    }

    if (Test-Path -LiteralPath $runtimeRoot) {
        Remove-Item -LiteralPath $runtimeRoot -Recurse -Force
    }
    New-Item -ItemType Directory -Force -Path (Split-Path -Parent $runtimeRoot) | Out-Null
    $runtimeModules = @(
        "java.base", "java.logging", "java.sql", "java.naming", "java.management",
        "java.instrument", "java.xml", "java.desktop", "java.net.http", "jdk.crypto.ec",
        "jdk.unsupported", "java.security.jgss", "java.security.sasl", "jdk.management",
        "jdk.httpserver"
    )
    & $jlinkPath --no-header-files --no-man-pages --compress=2 --strip-debug --add-modules ($runtimeModules -join ",") --output $runtimeRoot
    if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $runtimeJava -PathType Leaf)) {
        throw "Failed to generate the private Java 21 runtime using jlink."
    }
}

$buildArgs = @(
    "@tauri-apps/cli",
    "build",
    "--config",
    $configFile
)
if ($Profile -eq "PRIVATE_FIRST_INSTALL") {
    $buildArgs += "--no-sign"
}
switch ($BundleType) {
    "MSI"  { $buildArgs += @("--bundles", "msi") }
    "NSIS" { $buildArgs += @("--bundles", "nsis") }
    "ALL"  { }
}

# Limpar cache incremental do executável para garantir sincronismo com novos chunks do Vite
Remove-Item -Path "$repoRoot\src-tauri\target\release\build\kovian-desktop-*", "$repoRoot\src-tauri\target\release\deps\kovian_desktop-*", "$repoRoot\src-tauri\target\release\kovian-desktop.*" -Recurse -Force -ErrorAction SilentlyContinue

$buildStartedAt = Get-Date
& npx @buildArgs
if ($LASTEXITCODE -ne 0) { throw "Falha na geração dos instaladores Tauri." }

$requiredBundles = switch ($BundleType) {
    "MSI"  { @("msi") }
    "NSIS" { @("nsis") }
    default { @("msi", "nsis") }
}
foreach ($bundle in $requiredBundles) {
    $bundlePath = if ($bundle -eq "msi") {
        "$repoRoot\src-tauri\target\release\bundle\msi\KOVIAN_${appVersion}_x64_en-US.msi"
    } else {
        "$repoRoot\src-tauri\target\release\bundle\nsis\KOVIAN_${appVersion}_x64-setup.exe"
    }
    if (-not (Test-Path -LiteralPath $bundlePath -PathType Leaf)) {
        throw "Tauri reported success but the requested $bundle installer is missing: '$bundlePath'."
    }
    if ((Get-Item -LiteralPath $bundlePath).LastWriteTime -lt $buildStartedAt.AddSeconds(-5)) {
        throw "The requested $bundle installer was not refreshed by this build; refusing to publish a stale artifact."
    }
}

# 5. Store installers outside Vite's dist/ directory, which is recreated on every frontend build.
Write-Host "`n[4/4] Disponibilizando instaladores em artifacts/installers/..." -ForegroundColor Yellow
$destDir = "$repoRoot\artifacts\installers"
New-Item -ItemType Directory -Force -Path $destDir | Out-Null

$msi = "$repoRoot\src-tauri\target\release\bundle\msi\KOVIAN_${appVersion}_x64_en-US.msi"
$nsis = "$repoRoot\src-tauri\target\release\bundle\nsis\KOVIAN_${appVersion}_x64-setup.exe"

$artifactsToSign = [System.Collections.Generic.List[string]]::new()
$updaterArtifactPaths = [System.Collections.Generic.List[string]]::new()

if ($requiredBundles -contains "msi") {
    if (-not (Test-Path -LiteralPath $msi -PathType Leaf)) { throw "Requested MSI artifact is missing: $msi" }
    $msiDest = Join-Path $destDir "KOVIAN_${appVersion}_x64_en-US.msi"
    Copy-Item -LiteralPath $msi -Destination $msiDest -Force
    $artifactsToSign.Add($msiDest)
}
if ($requiredBundles -contains "nsis") {
    if (-not (Test-Path -LiteralPath $nsis -PathType Leaf)) { throw "Requested NSIS artifact is missing: $nsis" }
    $nsisDest = Join-Path $destDir "KOVIAN_${appVersion}_x64-setup.exe"
    Copy-Item -LiteralPath $nsis -Destination $nsisDest -Force
    $artifactsToSign.Add($nsisDest)
}

if ($Profile -eq "AUTO_UPDATE" -or $Profile -eq "PRIVATE_LOCAL_AUTO_UPDATE") {
    $updaterPackages = @(
        Get-ChildItem -LiteralPath "$repoRoot\src-tauri\target\release\bundle" -Recurse -File -Filter "*.zip" |
            Where-Object { $_.LastWriteTime -ge $buildStartedAt.AddSeconds(-5) }
    )

    if ($updaterPackages.Count -eq 0) {
        $sourceInstaller = if ($requiredBundles -contains "nsis") { $nsis } else { $msi }
        if (-not (Test-Path -LiteralPath $sourceInstaller -PathType Leaf)) {
            throw "No fresh Tauri updater ZIP was generated and no matching installer is available for fallback packaging."
        }
        $zipName = if ($requiredBundles -contains "nsis") {
            "KOVIAN_${appVersion}_x64-setup.nsis.zip"
        } else {
            "KOVIAN_${appVersion}_x64_en-US.msi.zip"
        }
        $zipDest = Join-Path $destDir $zipName
        if (Test-Path -LiteralPath $zipDest) { Remove-Item -LiteralPath $zipDest -Force }
        Compress-Archive -LiteralPath $sourceInstaller -DestinationPath $zipDest -CompressionLevel Optimal
        & npx @tauri-apps/cli signer sign --app-version $appVersion $zipDest
        if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath "$zipDest.sig" -PathType Leaf)) {
            throw "Failed to create a version-bound signature for updater ZIP package: $zipDest"
        }
        $updaterPackages = @(Get-Item -LiteralPath $zipDest)
    }

    foreach ($package in $updaterPackages) {
        if ($package.Length -le 0) { throw "Empty Tauri updater package: $($package.Name)." }
        if ((Get-Item -LiteralPath $package.FullName).LastWriteTime -lt $buildStartedAt.AddSeconds(-5)) {
            throw "Updater package was not refreshed by this build: $($package.Name)."
        }
        $destination = Join-Path $destDir $package.Name
        if ((Resolve-Path $package.DirectoryName).Path -ne (Resolve-Path $destDir).Path) {
            Copy-Item -LiteralPath $package.FullName -Destination $destination -Force
        } else {
            $destination = $package.FullName
        }
        $updaterArtifactPaths.Add($destination)
        $artifactsToSign.Add($destination)
    }

    foreach ($artifactPath in ($artifactsToSign | Select-Object -Unique)) {
        $signaturePath = "$artifactPath.sig"
        if (Test-Path -LiteralPath $signaturePath) { Remove-Item -LiteralPath $signaturePath -Force }
        & npx @tauri-apps/cli signer sign --app-version $appVersion $artifactPath
        if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $signaturePath -PathType Leaf)) {
            throw "Failed to create a version-bound Minisign signature for $artifactPath"
        }
    }

    $verifyArgs = @("scripts/verify-installers-sig.mjs", "--version", $appVersion, "--bundle-type", $BundleType)
    foreach ($updaterPath in $updaterArtifactPaths) {
        $verifyArgs += @("--updater-file", (Split-Path -Leaf $updaterPath))
    }
    & node @verifyArgs
    if ($LASTEXITCODE -ne 0) { throw "Cryptographic signature verification failed for the generated $appVersion artifacts." }
    Write-Host "Verified and exported $($updaterPackages.Count) version-bound signed updater package(s)." -ForegroundColor Green
}

Write-Host "`n==========================================================" -ForegroundColor Green
Write-Host "  INSTALADORES GERADOS E DISPONIBILIZADOS COM SUCESSO!     " -ForegroundColor Green
Write-Host "==========================================================" -ForegroundColor Green
Get-ChildItem -Path $destDir | Select-Object Name, Length, LastWriteTime | Format-Table -AutoSize
Get-FileHash -Path "$destDir\*" -Algorithm SHA256 | Select-Object Path, Hash | Format-List

} finally {
    if ($decryptedBytes -is [byte[]] -and $decryptedBytes.Length -gt 0) {
        [Array]::Clear($decryptedBytes, 0, $decryptedBytes.Length)
    }
    $decryptedBytes = $null
    if ($Profile -eq "PRIVATE_LOCAL_AUTO_UPDATE") {
        Remove-Item Env:TAURI_SIGNING_PRIVATE_KEY -ErrorAction SilentlyContinue
        Remove-Item Env:KOVIAN_UPDATER_PUBLIC_KEY -ErrorAction SilentlyContinue
        Remove-Item Env:KOVIAN_UPDATER_ENDPOINT -ErrorAction SilentlyContinue
    }
}
