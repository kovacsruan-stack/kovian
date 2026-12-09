<#
.SYNOPSIS
    Publicador local de releases assinadas do KOVIAN 2.0 (Canal BETA / STABLE).
.DESCRIPTION
    Realiza a validação criptográfica Minisign Ed25519, preparação em staging,
    publicação atômica em pastas locais, verificação de imutabilidade e registro no Update Center do Spring Boot.
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$Version,

    [ValidateSet("BETA", "STABLE")]
    [string]$Channel = "BETA",

    [string]$ArtifactDir,

    [string]$TargetDir = "C:\ProgramData\KOVIAN\releases",

    [string]$StagingDir = "C:\ProgramData\KOVIAN\release-inbox",

    [string]$StorageRoot,

    [string]$ApiBaseUrl = "http://127.0.0.1:18741",

    [string]$ReleaseNotes = "KOVIAN 2.0 release para Studio RK",

    [switch]$RegisterWithApi,

    [switch]$Force
)

$ErrorActionPreference = "Stop"

$repoRoot = Split-Path -Parent $PSScriptRoot

if (-not $ArtifactDir) {
    $ArtifactDir = Join-Path $repoRoot "artifacts\installers"
}
if (-not $StorageRoot) {
    if ([string]::IsNullOrWhiteSpace($env:LOCALAPPDATA)) {
        throw "LOCALAPPDATA is required for the per-user KOVIAN updater storage directory."
    }
    $StorageRoot = Join-Path $env:LOCALAPPDATA "KOVIAN\releases"
}

# Platform release writes require a genuine PLATFORM_ADMIN session, not the
# desktop-local owner token. Never echo or persist the token in release artifacts.
$resolvedAdminToken = $env:KOVIAN_ADMIN_SESSION_TOKEN
$resolvedAdminToken = if ([string]::IsNullOrWhiteSpace($resolvedAdminToken)) { $null } else { $resolvedAdminToken.Trim() }
$registerWithApiEffective = $RegisterWithApi -or -not [string]::IsNullOrWhiteSpace($resolvedAdminToken)
if ($RegisterWithApi -and -not $resolvedAdminToken) {
    throw "REGISTER_WITH_API_REQUIRES_PLATFORM_ADMIN: configure KOVIAN_ADMIN_SESSION_TOKEN. A sessão DESKTOP_LOCAL_OWNER não pode publicar releases."
}

# 1. Validar formato SemVer
if ($Version -notmatch "^v?(\d+)\.(\d+)\.(\d+)(?:-([0-9A-Za-z.-]+))?$") {
    throw "A versão fornecida '$Version' não é um SemVer válido (ex: 1.0.1, 1.0.2-beta.1)."
}
$cleanVersion = $Version.TrimStart("v")

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "  KOVIAN 2.0 - LOCAL RELEASE PUBLISHER (STUDIO RK)         " -ForegroundColor Cyan
Write-Host "  Version: $cleanVersion | Channel: $Channel" -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

# 2. Verificar imutabilidade antes de qualquer operação (UNSAFE_FORCE_DISABLED em produção)
$publishDir = Join-Path $TargetDir "$Channel\$cleanVersion"
$storageVersionDir = Join-Path $StorageRoot $cleanVersion
if (Test-Path -LiteralPath $publishDir -PathType Container) {
    $existingPublished = @(Get-ChildItem -LiteralPath $publishDir -File)
    if ($existingPublished.Count -gt 0 -and -not $Force) {
        throw "RELEASE_ALREADY_EXISTS: A versão '$cleanVersion' já foi publicada no canal '$Channel' e é imutável ($publishDir). Para sobrescrever em ambiente controlado de testes, forneça o parâmetro -Force."
    }
}
if (Test-Path -LiteralPath $storageVersionDir -PathType Container) {
    $existingStorage = @(Get-ChildItem -LiteralPath $storageVersionDir -File)
    if ($existingStorage.Count -gt 0 -and -not $Force) {
        throw "STORAGE_RELEASE_ALREADY_EXISTS: A versão '$cleanVersion' já existe em '$storageVersionDir' e é imutável."
    }
}

# 3. Localizar pacote updater .zip e assinatura .sig com matching estrito
if (-not (Test-Path -LiteralPath $ArtifactDir -PathType Container)) {
    throw "Diretório de artefatos não encontrado: '$ArtifactDir'."
}

$zipCandidates = Get-ChildItem -LiteralPath $ArtifactDir -File -Filter "*.zip"
if ($zipCandidates.Count -eq 0) {
    throw "Nenhum pacote .zip de atualização encontrado em '$ArtifactDir'."
}

$matchingZips = @($zipCandidates | Where-Object { $_.Name -like "*$cleanVersion*" })
if ($matchingZips.Count -eq 0) {
    throw "Nenhum pacote .zip de atualização corresponde à versão '$cleanVersion' em '$ArtifactDir'."
}

if ($matchingZips.Count -gt 1) {
    $x64Zips = @($matchingZips | Where-Object { $_.Name -like "*x64*" -or $_.Name -like "*windows*" })
    if ($x64Zips.Count -eq 1) {
        $zipFile = $x64Zips[0]
    } else {
        throw "Múltiplos pacotes .zip encontrados para a versão '$cleanVersion' em '$ArtifactDir'. Especifique o artefato com precisão."
    }
} else {
    $zipFile = $matchingZips[0]
}

$sigFile = "$($zipFile.FullName).sig"
if (-not (Test-Path -LiteralPath $sigFile -PathType Leaf)) {
    $sigFileAlt = Join-Path $ArtifactDir "$($zipFile.Name).sig"
    if (Test-Path -LiteralPath $sigFileAlt -PathType Leaf) {
        $sigFile = $sigFileAlt
    } else {
        throw "Arquivo de assinatura Minisign não encontrado: '$sigFile'."
    }
}

Write-Host "[1/5] Pacote de atualização localizado: $($zipFile.FullName)" -ForegroundColor Yellow
Write-Host "      Assinatura localizada: $sigFile" -ForegroundColor Gray

# 4. Validar assinatura criptográfica Minisign
$secretsDir = Join-Path $env:LOCALAPPDATA "KOVIAN\secrets"
$pubKeyPath = Join-Path $secretsDir "tauri-updater.private.key.pub"
if (-not (Test-Path -LiteralPath $pubKeyPath -PathType Leaf)) {
    throw "Chave pública do Tauri Updater não encontrada em: '$pubKeyPath'."
}

Write-Host "[2/5] Validando integridade criptográfica Minisign Ed25519..." -ForegroundColor Yellow
Set-Location $repoRoot
& node scripts/tauri-signature-tool.mjs verify "$($zipFile.FullName)" "$sigFile" "$pubKeyPath"
if ($LASTEXITCODE -ne 0) {
    throw "FALHA CRÍTICA DE INTEGRIDADE: A assinatura Minisign do pacote '$($zipFile.Name)' é INVÁLIDA."
}
Write-Host "Assinatura Ed25519 VÁLIDA e autenticada com sucesso." -ForegroundColor Green

# 5. Calcular SHA-256 e tamanho
$sha256 = (Get-FileHash -LiteralPath $zipFile.FullName -Algorithm SHA256).Hash.ToLowerInvariant()
$sizeBytes = $zipFile.Length
$sigContent = (Get-Content -LiteralPath $sigFile -Raw).Trim()

# 5.1 Inspecionar apenas o escopo de schema aprovado para releases.
# V42 permanece fora da autorização atual e nunca pode ser inferida como alvo.
$migrationDir = Join-Path $repoRoot "apps\api\src\main\resources\db\migration"
$approvedSchemaVersion = 41
$targetSchema = $approvedSchemaVersion
$minSchema = [Math]::Max(1, $approvedSchemaVersion - 4)

if (-not (Test-Path -LiteralPath $migrationDir -PathType Container)) {
    throw "Diretório de migrations não encontrado: $migrationDir"
}

$migrationFiles = Get-ChildItem -LiteralPath $migrationDir -File -Filter "V*__*.sql"
$versions = @()
foreach ($f in $migrationFiles) {
    if ($f.Name -match "^V(\d+)__") {
        $versions += [int]$matches[1]
    }
}

if ($versions -notcontains $approvedSchemaVersion) {
    throw "Release bloqueada: migration aprovada V$approvedSchemaVersion não foi encontrada."
}

$unapprovedVersions = @($versions | Where-Object { $_ -gt $approvedSchemaVersion } | Sort-Object -Unique)
if ($unapprovedVersions.Count -gt 0) {
    Write-Warning ("Migrations fora do escopo aprovado serão ignoradas no manifesto: " + ($unapprovedVersions -join ", "))
}

Write-Host "[3/5] Metadados calculados:" -ForegroundColor Yellow
Write-Host "      SHA-256: $sha256" -ForegroundColor Gray
Write-Host "      Tamanho: $sizeBytes bytes" -ForegroundColor Gray
Write-Host "      Esquema alvo detectado: V$targetSchema (mínimo: V$minSchema)" -ForegroundColor Gray

# 6. Staging na pasta de inbox
$stageDirVersion = Join-Path $StagingDir $cleanVersion
New-Item -ItemType Directory -Force -Path $stageDirVersion | Out-Null
Copy-Item -LiteralPath $zipFile.FullName -Destination (Join-Path $stageDirVersion $zipFile.Name) -Force
Copy-Item -LiteralPath $sigFile -Destination (Join-Path $stageDirVersion "$($zipFile.Name).sig") -Force
Write-Host "[4/5] Artefatos preparados em staging: $stageDirVersion" -ForegroundColor Green

# 7. Publicação atômica na pasta de destino local
$channelDir = Join-Path $TargetDir $Channel
New-Item -ItemType Directory -Force -Path $channelDir | Out-Null
$tmpPublishDir = Join-Path $channelDir ".tmp-$cleanVersion-$PID"
if (Test-Path -LiteralPath $tmpPublishDir) {
    Remove-Item -LiteralPath $tmpPublishDir -Recurse -Force
}
New-Item -ItemType Directory -Force -Path $tmpPublishDir | Out-Null
Copy-Item -LiteralPath $zipFile.FullName -Destination (Join-Path $tmpPublishDir $zipFile.Name) -Force
Copy-Item -LiteralPath $sigFile -Destination (Join-Path $tmpPublishDir "$($zipFile.Name).sig") -Force

# Atomic rename to final release directory. Existing SemVer targets are never replaced.
if (Test-Path -LiteralPath $publishDir) {
    throw "RELEASE_ALREADY_EXISTS: destination appeared during publication; refusing overwrite."
}
Move-Item -LiteralPath $tmpPublishDir -Destination $publishDir

# Stage and atomically publish the Spring Boot storage copy.
New-Item -ItemType Directory -Force -Path $StorageRoot | Out-Null
$tmpStorageDir = Join-Path $StorageRoot ".tmp-$cleanVersion-$PID"
if (Test-Path -LiteralPath $tmpStorageDir) {
    throw "STORAGE_STAGING_EXISTS: refusing to reuse a previous temporary storage directory."
}
New-Item -ItemType Directory -Force -Path $tmpStorageDir | Out-Null
$storageArtifact = Join-Path $tmpStorageDir "tauri-updater"
Copy-Item -LiteralPath $zipFile.FullName -Destination $storageArtifact
Copy-Item -LiteralPath $sigFile -Destination (Join-Path $tmpStorageDir "tauri-updater.sig")
$publishedStorageHash = (Get-FileHash -LiteralPath $storageArtifact -Algorithm SHA256).Hash.ToLowerInvariant()
if ($publishedStorageHash -ne $sha256.ToLowerInvariant()) {
    throw "STORAGE_HASH_MISMATCH: copied updater artifact differs from the verified source."
}
if (Test-Path -LiteralPath $storageVersionDir) {
    throw "STORAGE_RELEASE_ALREADY_EXISTS: destination appeared during publication; refusing overwrite."
}
Move-Item -LiteralPath $tmpStorageDir -Destination $storageVersionDir
Write-Host "Artefatos publicados atomicamente em: $publishDir" -ForegroundColor Green
Write-Host "Artefatos copiados para armazenamento Spring Boot: $storageVersionDir\tauri-updater" -ForegroundColor Green

# 8. Registrar no Update Center do Spring Boot (se solicitado ou se token estiver disponível)
$publicationStatus = "FILES_STAGED_LOCAL_ONLY"
if ($registerWithApiEffective) {
    Write-Host "`n[5/5] Registrando release no Spring Boot Update Center..." -ForegroundColor Yellow
    try {
        $headers = @{
            "Content-Type" = "application/json"
            "Origin" = "http://127.0.0.1:18741"
            "X-Kovian-Admin-Token" = $resolvedAdminToken
        }

        # 8.1 Criar Draft com esquemas dinâmicos
        $draftPayload = @{
            version = $cleanVersion
            channel = $Channel
            targetSchemaVersion = $targetSchema
            minSchemaVersion = $minSchema
            releaseNotes = $ReleaseNotes
            mandatory = $false
        } | ConvertTo-Json

        $draftRes = Invoke-RestMethod -Uri "$ApiBaseUrl/api/platform/releases" -Method Post -Headers $headers -Body $draftPayload
        $releaseId = $draftRes
        Write-Host "Draft de release criado: $releaseId" -ForegroundColor Green

        # 8.2 Anexar componente tauri-updater
        $componentPayload = @{
            name = "tauri-updater"
            version = $cleanVersion
            artifactUri = "$cleanVersion/tauri-updater"
            sha256 = $sha256
            sizeBytes = $sizeBytes
            signature = $sigContent
            contentType = "application/zip"
        } | ConvertTo-Json

        Invoke-RestMethod -Uri "$ApiBaseUrl/api/platform/releases/$releaseId/components" -Method Post -Headers $headers -Body $componentPayload | Out-Null
        Write-Host "Componente 'tauri-updater' anexado com sucesso." -ForegroundColor Green

        # 8.3 Submeter para revisão
        Invoke-RestMethod -Uri "$ApiBaseUrl/api/platform/releases/$releaseId/submit-for-review" -Method Post -Headers $headers | Out-Null
        Write-Host "Release submetida para revisão." -ForegroundColor Green

        # 8.4 Aprovar release
        Invoke-RestMethod -Uri "$ApiBaseUrl/api/platform/releases/$releaseId/approve" -Method Post -Headers $headers | Out-Null
        Write-Host "Release aprovada pelo administrador." -ForegroundColor Green

        # 8.5 Publicar release
        $publishPayload = @{
            channel = $Channel
            platform = "windows-x64"
            signerIdentity = "STUDIO-RK-LOCAL-UPDATER"
        } | ConvertTo-Json

        $manifest = Invoke-RestMethod -Uri "$ApiBaseUrl/api/platform/releases/$releaseId/publish" -Method Post -Headers $headers -Body $publishPayload
        $publicationStatus = "PUBLISHED_AND_REGISTERED"
        Write-Host "RELEASE PUBLICADA COM SUCESSO NO UPDATE CENTER!" -ForegroundColor Green
        Write-Host "Manifesto gerado: Versão $($manifest.release.version) no canal $($manifest.release.channel)" -ForegroundColor Cyan
    } catch {
        $publicationStatus = "FILES_STAGED_API_REGISTRATION_FAILED"
        Write-Warning "AVISO DE INTEGRAÇÃO: Os artefatos foram publicados localmente em '$publishDir', mas o registro na API falhou: $($_.Exception.Message)"
        Write-Host "Status final: $publicationStatus" -ForegroundColor Yellow
    }
} else {
    Write-Host "`n[5/5] Publicação física concluída (status: $publicationStatus)." -ForegroundColor Yellow
}

Write-Host "`n==========================================================" -ForegroundColor Green
Write-Host "  PUBLICAÇÃO LOCAL CONCLUÍDA! Status: $publicationStatus   " -ForegroundColor Green
if ($publicationStatus -eq "FILES_STAGED_API_REGISTRATION_FAILED") {
    throw "FILES_STAGED_API_REGISTRATION_FAILED: os arquivos locais foram preparados, mas o registro no Update Center não foi concluído."
}
Write-Host "==========================================================" -ForegroundColor Green
Get-ChildItem -LiteralPath $publishDir | Select-Object Name, Length, LastWriteTime | Format-Table -AutoSize
