#Requires -Version 5.1
<#
.SYNOPSIS
    Inicializa e valida o contêiner dedicado PostgreSQL 16 para o KOVIAN Desktop (Studio RK).
.DESCRIPTION
    Garante a persistência local em 127.0.0.1:5434 com volume nomeado, sem portas públicas,
    resolvendo ou provisionando credenciais protegidas via Windows DPAPI.
#>
[CmdletBinding()]
param(
    [string]$ComposeFile = "$PSScriptRoot\..\desktop\docker-compose.desktop-postgres.yml",
    [int]$Port = 5434,
    [string]$ExpectedDatabase = "kovian",
    [string]$ExpectedUser = "kovian",
    [int]$TimeoutSeconds = 30
)

$ErrorActionPreference = "Stop"

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "   KOVIAN 2.0 - INICIALIZADOR POSTGRESQL DEDICADO DESKTOP" -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

# 1. Verificar Docker
try {
    $dockerInfo = docker info --format '{{.ServerVersion}}' 2>$null
    if (-not $dockerInfo) {
        Write-Error "Docker daemon não está em execução ou acessível. Inicie o Docker Desktop."
        exit 1
    }
    Write-Host "[OK] Docker operacional (versão $dockerInfo)" -ForegroundColor Green
} catch {
    Write-Error "Falha ao consultar Docker: $_"
    exit 1
}

# 2. Resolução/Provisionamento seguro da senha via DPAPI
Add-Type -AssemblyName System.Security
$dpapiEntropy = [System.Text.Encoding]::UTF8.GetBytes("KOVIAN-DATABASE-PASSWORD-DPAPI")
$vaultDir = if ($env:LOCALAPPDATA) { Join-Path $env:LOCALAPPDATA "KOVIAN\vault" } else { "artifacts/private-install/vault" }
$dpapiFile = Join-Path $vaultDir "database_password.dpapi"

if (-not (Test-Path $vaultDir)) {
    New-Item -ItemType Directory -Path $vaultDir -Force | Out-Null
}

if (-not $env:KOVIAN_DATABASE_PASSWORD) {
    if (Test-Path $dpapiFile) {
        try {
            $protectedBytes = [System.IO.File]::ReadAllBytes($dpapiFile)
            $unprotectedBytes = [System.Security.Cryptography.ProtectedData]::Unprotect(
                $protectedBytes,
                $dpapiEntropy,
                [System.Security.Cryptography.DataProtectionScope]::CurrentUser
            )
            $env:KOVIAN_DATABASE_PASSWORD = [System.Text.Encoding]::UTF8.GetString($unprotectedBytes).Trim()
            Write-Host "[OK] Credencial recuperada do cofre DPAPI em $dpapiFile" -ForegroundColor Green
        } catch {
            Write-Error "FALHA CRÍTICA DE SEGURANÇA: Não foi possível descriptografar $dpapiFile no escopo CurrentUser via DPAPI: $_"
            exit 1
        }
    } else {
        # Verificar se o contêiner já existe com senha definida para sincronização idêntica
        $existingPw = $null
        $existingEnv = docker inspect kovian-local-persistent-postgres-1 --format '{{range .Config.Env}}{{println .}}{{end}}' 2>$null | Where-Object { $_ -like "POSTGRES_PASSWORD=*" }
        if (-not $existingEnv) {
            $existingEnv = docker inspect kovian-desktop-postgres --format '{{range .Config.Env}}{{println .}}{{end}}' 2>$null | Where-Object { $_ -like "POSTGRES_PASSWORD=*" }
        }
        if ($existingEnv) {
            $existingPw = $existingEnv.Substring("POSTGRES_PASSWORD=".Length).Trim()
            Write-Host "[INFO] Contêiner existente detectado; persistindo credencial no cofre DPAPI..." -ForegroundColor Cyan
        } else {
            Write-Host "[INFO] Provisionando nova credencial aleatória de 32 bytes via DPAPI..." -ForegroundColor Yellow
            $randBytes = New-Object byte[] 32
            [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($randBytes)
            $existingPw = [BitConverter]::ToString($randBytes).Replace("-", "").ToLowerInvariant()
        }

        # Proteger via DPAPI CurrentUser e salvar atomicamente
        $plainBytes = [System.Text.Encoding]::UTF8.GetBytes($existingPw)
        $protectedBytes = [System.Security.Cryptography.ProtectedData]::Protect(
            $plainBytes,
            $dpapiEntropy,
            [System.Security.Cryptography.DataProtectionScope]::CurrentUser
        )
        $tempFile = "$dpapiFile.tmp"
        [System.IO.File]::WriteAllBytes($tempFile, $protectedBytes)
        Move-Item -LiteralPath $tempFile -Destination $dpapiFile -Force
        $env:KOVIAN_DATABASE_PASSWORD = $existingPw
        Write-Host "[OK] Credencial DPAPI persistida com sucesso em $dpapiFile" -ForegroundColor Green
    }
}

# 2.1 Provisionar credencial independente e restrita para a aplicação
$appDpapiEntropy = [System.Text.Encoding]::UTF8.GetBytes("KOVIAN-DATABASE-APP-PASSWORD-DPAPI")
$appDpapiFile = Join-Path $vaultDir "database_app_password.dpapi"
if (Test-Path $appDpapiFile) {
    try {
        $appProtectedBytes = [System.IO.File]::ReadAllBytes($appDpapiFile)
        $appPlainBytes = [System.Security.Cryptography.ProtectedData]::Unprotect(
            $appProtectedBytes,
            $appDpapiEntropy,
            [System.Security.Cryptography.DataProtectionScope]::CurrentUser
        )
        $appPassword = [System.Text.Encoding]::UTF8.GetString($appPlainBytes).Trim()
        [System.Array]::Clear($appPlainBytes, 0, $appPlainBytes.Length)
        if ($appPassword.Length -lt 32) { throw "Stored application database password is invalid." }
    } catch {
        Write-Error "FALHA CRÍTICA: Não foi possível recuperar a credencial de runtime via DPAPI: $_"
        exit 1
    }
} else {
    $appRandom = New-Object byte[] 32
    [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($appRandom)
    $appPassword = [BitConverter]::ToString($appRandom).Replace("-", "").ToLowerInvariant()
    [System.Array]::Clear($appRandom, 0, $appRandom.Length)
    $appPlainBytes = [System.Text.Encoding]::UTF8.GetBytes($appPassword)
    $appProtectedBytes = [System.Security.Cryptography.ProtectedData]::Protect(
        $appPlainBytes,
        $appDpapiEntropy,
        [System.Security.Cryptography.DataProtectionScope]::CurrentUser
    )
    [System.Array]::Clear($appPlainBytes, 0, $appPlainBytes.Length)
    $appTempFile = "$appDpapiFile.tmp"
    [System.IO.File]::WriteAllBytes($appTempFile, $appProtectedBytes)
    Move-Item -LiteralPath $appTempFile -Destination $appDpapiFile -Force
}
Write-Host "[OK] Credencial de runtime independente protegida por DPAPI." -ForegroundColor Green
# 3. Inspecionar contêiner que publica na porta designada
$rawContainer = docker ps --filter "publish=$Port" --format "{{.ID}}|{{.Names}}|{{.Image}}|{{.Ports}}|{{.Status}}"
if ($rawContainer) {
    $parts = $rawContainer.Split('|')
    $cId = $parts[0]
    $cName = $parts[1]
    $cImage = $parts[2]
    $cPorts = $parts[3]
    $cStatus = $parts[4]

    Write-Host "[INFO] Contêiner existente detectado na porta ${Port}: $cName ($cStatus)" -ForegroundColor Yellow

    # Validação de segurança de bind: deve estar restrito ao loopback (127.0.0.1)
    if ($cPorts -notmatch "127\.0\.0\.1:$Port") {
        Write-Error "ALERTA DE SEGURANÇA: O contêiner $cName na porta $Port não possui bind estrito em 127.0.0.1 (Mapeamento: $cPorts). Risco de exposição em rede."
        exit 1
    }
    Write-Host "[OK] Bind verificado estritamente em 127.0.0.1:$Port" -ForegroundColor Green

    # Validação de imagem: deve ser postgres:16-alpine
    if ($cImage -notmatch "^postgres(:|/)") {
        Write-Error "CONFLITO CRÍTICO: O serviço na porta $Port utiliza imagem não reconhecida ('$cImage'). Esperado: postgres:16-alpine."
        exit 1
    }
    Write-Host "[OK] Imagem do motor validada: $cImage" -ForegroundColor Green

    # Validação de versão major 16
    $versionOutput = docker exec $cId postgres --version 2>&1
    if ($versionOutput -match "16\.") {
        Write-Host "[OK] Versão do servidor PostgreSQL validada: $versionOutput" -ForegroundColor Green
    } else {
        Write-Error "ERRO FATAL: Versão do PostgreSQL divergente do padrão 16: $versionOutput"
        exit 1
    }

    # Validação de volume montado
    $mounts = docker inspect $cId --format '{{json .Mounts}}' 2>$null
    if ($mounts -and $mounts.Contains("/var/lib/postgresql/data")) {
        Write-Host "[OK] Volume persistente verificado em /var/lib/postgresql/data." -ForegroundColor Green
    } else {
        Write-Error "ERRO FATAL: Contêiner não possui volume persistente mapeado para /var/lib/postgresql/data. Persistência não assegurada."
        exit 1
    }

    # Validação de prontidão do banco e usuário esperados
    $pgReady = docker exec $cId pg_isready -h 127.0.0.1 -p 5432 -U $ExpectedUser -d $ExpectedDatabase 2>&1
    if ($LASTEXITCODE -ne 0) {
        Write-Error "ERRO FATAL: pg_isready falhou para banco '$ExpectedDatabase' e usuário '$ExpectedUser': $pgReady"
        exit 1
    }

    # Consulta autenticada de validação
    $authCheck = docker exec -e PGPASSWORD=$env:KOVIAN_DATABASE_PASSWORD $cId psql -h 127.0.0.1 -p 5432 -U $ExpectedUser -d $ExpectedDatabase -c "SELECT 1" 2>&1
    if ($LASTEXITCODE -ne 0) {
        Write-Error "ERRO FATAL: Falha na autenticação ou consulta com o usuário '$ExpectedUser' no banco '$ExpectedDatabase': $authCheck"
        exit 1
    }
    Write-Host "[OK] pg_isready e consulta autenticada 'SELECT 1' validados com sucesso." -ForegroundColor Green
} else {
    Write-Host "[INFO] Nenhum contêiner escutando na porta ${Port}. Iniciando via $ComposeFile..." -ForegroundColor Cyan
    docker compose -f $ComposeFile up -d
}

# 4. Aguardar disponibilidade e saúde
Write-Host "[INFO] Aguardando prontidão do PostgreSQL no loopback 127.0.0.1:$Port..." -ForegroundColor Cyan
$elapsed = 0
$healthy = $false

while ($elapsed -lt $TimeoutSeconds) {
    Start-Sleep -Seconds 2
    $elapsed += 2

    # Teste de handshake PostgreSQL no loopback (SSLRequest probe RFC)
    try {
        $tcp = New-Object System.Net.Sockets.TcpClient
        $iar = $tcp.BeginConnect("127.0.0.1", $Port, $null, $null)
        $wait = $iar.AsyncWaitHandle.WaitOne(500, $false)
        if ($wait -and $tcp.Connected) {
            $stream = $tcp.GetStream()
            $sslProbe = [byte[]]@(0x00, 0x00, 0x00, 0x08, 0x04, 0xd2, 0x16, 0x2f)
            $stream.Write($sslProbe, 0, $sslProbe.Length)
            $buf = New-Object byte[] 1
            $stream.ReadTimeout = 1000
            $n = $stream.Read($buf, 0, 1)
            $tcp.Close()
            if ($n -eq 1 -and ([char]$buf[0] -eq 'S' -or [char]$buf[0] -eq 'N')) {
                $healthy = $true
                break
            }
        } else {
            $tcp.Close()
        }
    } catch {
        # aguardar próxima tentativa
    }
    Write-Host "  ...aguardando inicialização do banco ($elapsed/$TimeoutSeconds s)" -ForegroundColor Gray
}

if (-not $healthy) {
    Write-Error "Tempo limite esgotado ($TimeoutSeconds s) aguardando handshake PostgreSQL em 127.0.0.1:$Port."
    exit 1
}

Write-Host "[OK] PostgreSQL ativo e respondendo protocolo em 127.0.0.1:$Port!" -ForegroundColor Green
# 5. Provisionar e validar role de runtime sem privilégios administrativos
if (-not $cId) {
    $cId = docker ps --filter "publish=$Port" --format "{{.ID}}" | Select-Object -First 1
}
if (-not $cId) {
    Write-Error "Não foi possível identificar o contêiner PostgreSQL após o handshake."
    exit 1
}

$compatSql = @"
DO `$roles`$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN CREATE ROLE anon NOLOGIN; END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN CREATE ROLE authenticated NOLOGIN; END IF;
END
`$roles`$;
"@
$compatSql | docker exec -i -e "PGPASSWORD=$env:KOVIAN_DATABASE_PASSWORD" $cId psql -h 127.0.0.1 -p 5432 -U $ExpectedUser -d $ExpectedDatabase -v ON_ERROR_STOP=1

$roleExists = docker exec -e "PGPASSWORD=$env:KOVIAN_DATABASE_PASSWORD" $cId psql -h 127.0.0.1 -p 5432 -U $ExpectedUser -d $ExpectedDatabase -Atc "SELECT 1 FROM pg_roles WHERE rolname = 'kovian_app'" 2>&1
if ($LASTEXITCODE -ne 0) {
    Write-Error "Falha ao consultar roles do PostgreSQL: $roleExists"
    exit 1
}
if (-not $roleExists) {
    docker exec -e "PGPASSWORD=$env:KOVIAN_DATABASE_PASSWORD" $cId psql -h 127.0.0.1 -p 5432 -U $ExpectedUser -d $ExpectedDatabase -v ON_ERROR_STOP=1 -c "CREATE ROLE kovian_app WITH LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE"
    if ($LASTEXITCODE -ne 0) {
        Write-Error "Falha ao criar role kovian_app."
        exit 1
    }
}

$escapedAppPassword = $appPassword.Replace("'", "''")
$alterRoleSql = "ALTER ROLE kovian_app WITH LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE PASSWORD '$escapedAppPassword';"
$alterRoleSql | docker exec -i -e "PGPASSWORD=$env:KOVIAN_DATABASE_PASSWORD" $cId psql -h 127.0.0.1 -p 5432 -U $ExpectedUser -d $ExpectedDatabase -v ON_ERROR_STOP=1
if ($LASTEXITCODE -ne 0) {
    Write-Error "Falha ao provisionar a credencial da role kovian_app."
    exit 1
}

$runtimeCheck = docker exec -e "PGPASSWORD=$appPassword" $cId psql -h 127.0.0.1 -p 5432 -U kovian_app -d $ExpectedDatabase -Atc "SELECT current_user || '|' || r.rolsuper || '|' || r.rolbypassrls || '|' || r.rolcreatedb || '|' || r.rolcreaterole FROM pg_roles r WHERE r.rolname = current_user" 2>&1
if ($LASTEXITCODE -ne 0 -or ($runtimeCheck -ne "kovian_app|f|f|f|f" -and $runtimeCheck -ne "kovian_app|false|false|false|false")) {
    Write-Error "A role de runtime não passou na validação de privilégios: $runtimeCheck"
    exit 1
}
Write-Host "[OK] Role kovian_app autenticada, NOSUPERUSER, NOBYPASSRLS, NOCREATEDB e NOCREATEROLE." -ForegroundColor Green
Write-Host "[OK] Configuração de dados e isolamento verificada para perfil PRIVATE_FIRST_INSTALL." -ForegroundColor Green
exit 0
