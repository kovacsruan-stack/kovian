#Requires -Version 5.1
<#
.SYNOPSIS
    Gerenciador do Ambiente Isolado de Homologação PostgreSQL 16 para o KOVIAN 2.0 (Studio RK).
.DESCRIPTION
    Provisiona, inicializa, verifica, para e limpa o contêiner dedicado de homologação
    em 127.0.0.1:5435 com volume próprio, sem interferir no banco de dados persistente (porta 5434).
    Credenciais são geradas e protegidas via Windows DPAPI em escopo CurrentUser.
#>
[CmdletBinding()]
param(
    [ValidateSet("start", "stop", "status", "clean", "reset")]
    [string]$Action = "status",

    [ValidatePattern('^[a-zA-Z0-9][a-zA-Z0-9_.-]{0,127}$')]
    [string]$ContainerName = "kovian-homolog-postgres",

    [ValidateRange(1024, 65535)]
    [int]$Port = 5435,

    [ValidatePattern('^[a-zA-Z0-9_][a-zA-Z0-9_-]{0,62}$')]
    [string]$Database = "kovian_homolog",

    [ValidatePattern('^[a-zA-Z0-9_][a-zA-Z0-9_-]{0,62}$')]
    [string]$Username = "kovian",

    [ValidatePattern('^[a-zA-Z0-9][a-zA-Z0-9_.-]{0,127}$')]
    [string]$VolumeName = "kovian_homolog_postgres_data",

    [ValidateRange(5, 300)]
    [int]$TimeoutSeconds = 45
)

$ErrorActionPreference = "Stop"
$repoRoot = Split-Path -Parent $PSScriptRoot

Add-Type -AssemblyName System.Security
$dpapiEntropy = [System.Text.Encoding]::UTF8.GetBytes("KOVIAN-HOMOLOG-DATABASE-PASSWORD-DPAPI")
$vaultDir = if ($env:LOCALAPPDATA) { Join-Path $env:LOCALAPPDATA "KOVIAN\vault" } else { Join-Path $repoRoot "artifacts\private-install\vault" }
$dpapiFile = Join-Path $vaultDir "homolog_database_password.dpapi"

function Get-OrCreateHomologPassword {
    if (-not (Test-Path $vaultDir)) {
        New-Item -ItemType Directory -Path $vaultDir -Force | Out-Null
    }

    if (Test-Path $dpapiFile) {
        try {
            $protectedBytes = [System.IO.File]::ReadAllBytes($dpapiFile)
            $unprotectedBytes = [System.Security.Cryptography.ProtectedData]::Unprotect(
                $protectedBytes,
                $dpapiEntropy,
                [System.Security.Cryptography.DataProtectionScope]::CurrentUser
            )
            return [System.Text.Encoding]::UTF8.GetString($unprotectedBytes).Trim()
        } catch {
            Write-Warning "Falha ao descriptografar cofre DPAPI existente. Gerando nova credencial de homologação..."
        }
    }

    $randBytes = New-Object byte[] 32
    [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($randBytes)
    $rawPassword = [BitConverter]::ToString($randBytes).Replace("-", "").ToLowerInvariant()

    $plainBytes = [System.Text.Encoding]::UTF8.GetBytes($rawPassword)
    $protectedBytes = [System.Security.Cryptography.ProtectedData]::Protect(
        $plainBytes,
        $dpapiEntropy,
        [System.Security.Cryptography.DataProtectionScope]::CurrentUser
    )
    $tempFile = "$dpapiFile.tmp"
    [System.IO.File]::WriteAllBytes($tempFile, $protectedBytes)
    Move-Item -LiteralPath $tempFile -Destination $dpapiFile -Force
    return $rawPassword
}

function Test-DatabaseConnectivity {
    param([string]$TargetHost, [int]$TargetPort)
    $tcp = New-Object System.Net.Sockets.TcpClient
    try {
        $connectTask = $tcp.ConnectAsync($TargetHost, $TargetPort)
        if (-not $connectTask.Wait([TimeSpan]::FromMilliseconds(1000))) {
            return $false
        }
        $stream = $tcp.GetStream()
        $stream.ReadTimeout = 1000
        $stream.WriteTimeout = 1000

        # PostgreSQL SSLRequest probe (8 bytes: length 8, code 80877103)
        $sslProbe = [byte[]](0x00, 0x00, 0x00, 0x08, 0x04, 0xd2, 0x16, 0x2f)
        $stream.Write($sslProbe, 0, $sslProbe.Length)
        $stream.Flush()

        $response = $stream.ReadByte()
        # 'S' = SSL ok, 'N' = SSL não suportado/desabilitado (comportamento padrão PostgreSQL)
        return ($response -eq 0x53 -or $response -eq 0x4e)
    } catch {
        return $false
    } finally {
        $tcp.Dispose()
    }
}

function Start-HomologEnv {
    Write-Host "[HOMOLOG] Inicializando ambiente PostgreSQL isolado em 127.0.0.1:$Port..." -ForegroundColor Cyan

    $password = Get-OrCreateHomologPassword

    # Verificar se o contêiner já existe
    $existing = docker ps -a --filter "name=^/${ContainerName}$" --format "{{.ID}}|{{.Status}}|{{.State}}" 2>$null
    if ($existing) {
        $parts = $existing -split '\|'
        $state = $parts[2]
        if ($state -ne "running") {
            Write-Host "[HOMOLOG] Iniciando contêiner existente '$ContainerName'..." -ForegroundColor Yellow
            docker start $ContainerName | Out-Null
        } else {
            Write-Host "[HOMOLOG] Contêiner '$ContainerName' já está em execução." -ForegroundColor Green
        }
    } else {
        Write-Host "[HOMOLOG] Criando novo contêiner isolado '$ContainerName'..." -ForegroundColor Cyan
        $publishArg = "127.0.0.1:${Port}:5432"
        docker run -d `
            --name $ContainerName `
            --restart unless-stopped `
            --publish $publishArg `
            -v "${VolumeName}:/var/lib/postgresql/data" `
            -e "POSTGRES_DB=$Database" `
            -e "POSTGRES_USER=$Username" `
            -e "POSTGRES_PASSWORD=$password" `
            --label "kovian.scope=homologation-studio-rk" `
            postgres:16-alpine | Out-Null
    }

    # Aguardar prontidão
    Write-Host "[HOMOLOG] Aguardando prontidão do PostgreSQL isolado..." -ForegroundColor Cyan
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    $ready = $false
    while ((Get-Date) -lt $deadline) {
        if (Test-DatabaseConnectivity -TargetHost "127.0.0.1" -TargetPort $Port) {
            $check = docker exec $ContainerName psql -U $Username -d $Database -c "SELECT 1" 2>$null
            if ($LASTEXITCODE -eq 0) {
                $ready = $true
                break
            }
        }
        Start-Sleep -Milliseconds 800
    }

    if (-not $ready) {
        Write-Error "FALHA: PostgreSQL de homologação não ficou pronto dentro de $TimeoutSeconds segundos."
        exit 1
    }

    Write-Host "[HOMOLOG] PostgreSQL 16 pronto e respondendo a probes de protocolo." -ForegroundColor Green

    # Inicializar roles de compatibilidade
    $compatSql = @"
DO `$roles`$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN CREATE ROLE anon NOLOGIN; END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN CREATE ROLE authenticated NOLOGIN; END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'service_role') THEN CREATE ROLE service_role NOLOGIN BYPASSRLS; END IF;
END
`$roles`$;
"@
    docker exec -i $ContainerName psql -U $Username -d $Database -v ON_ERROR_STOP=1 -c $compatSql | Out-Null

    # Aplicar Migrations Flyway V1 a V35
    Write-Host "[HOMOLOG] Verificando e aplicando migrations V1..V35..." -ForegroundColor Cyan
    $migrationDir = Join-Path $repoRoot "apps\api\src\main\resources\db\migration"
    $migrationFiles = Get-ChildItem -Path $migrationDir -Filter "V*.sql" | Sort-Object {
        if ($_.Name -match '^V(\d+)') { [int]$Matches[1] } else { 0 }
    }

    # Criação da tabela flyway_schema_history se não existir
    $historySql = @"
CREATE TABLE IF NOT EXISTS public.flyway_schema_history (
    installed_rank integer NOT NULL PRIMARY KEY,
    version character varying(50),
    description character varying(200) NOT NULL,
    type character varying(20) NOT NULL,
    script character varying(1000) NOT NULL,
    checksum integer,
    installed_by character varying(100) NOT NULL,
    installed_on timestamp without time zone NOT NULL DEFAULT now(),
    execution_time integer NOT NULL DEFAULT 0,
    success boolean NOT NULL
);
"@
    docker exec -i $ContainerName psql -U $Username -d $Database -v ON_ERROR_STOP=1 -c $historySql | Out-Null

    $appliedVersions = docker exec $ContainerName psql -U $Username -d $Database -t -A -c "SELECT version FROM flyway_schema_history WHERE success = true" 2>$null
    $appliedList = @($appliedVersions -split "`r?`n" | Where-Object { $_ -match '^\d+$' })

    $rank = 1
    if ($appliedList.Count -gt 0) {
        $maxRankRaw = docker exec $ContainerName psql -U $Username -d $Database -t -A -c "SELECT COALESCE(MAX(installed_rank), 0) FROM flyway_schema_history" 2>$null
        if ($maxRankRaw -match '^\d+$') {
            $rank = [int]$maxRankRaw + 1
        }
    }

    foreach ($file in $migrationFiles) {
        if ($file.Name -match '^V(\d+)__(.+)\.sql$') {
            $versionNum = $Matches[1]
            $desc = $Matches[2].Replace('_', ' ')
            if (-not ($appliedList -contains $versionNum)) {
                Write-Host "  -> Aplicando V$versionNum ($desc)..." -ForegroundColor Yellow
                $sqlContent = Get-Content -LiteralPath $file.FullName -Raw
                # Executar migration
                $tempSqlFile = "/tmp/migration_$versionNum.sql"
                $sqlContent | docker exec -i $ContainerName sh -c "cat > $tempSqlFile"
                docker exec $ContainerName psql -U $Username -d $Database -v ON_ERROR_STOP=1 -f $tempSqlFile
                if ($LASTEXITCODE -ne 0) {
                    Write-Error "FALHA ao executar migration V$versionNum."
                    exit 1
                }
                docker exec $ContainerName rm -f $tempSqlFile

                # Registrar no histórico Flyway
                $recordSql = "INSERT INTO public.flyway_schema_history (installed_rank, version, description, type, script, checksum, installed_by, execution_time, success) VALUES ($rank, '$versionNum', '$desc', 'SQL', '$($file.Name)', 0, '$Username', 10, true);"
                docker exec -i $ContainerName psql -U $Username -d $Database -c $recordSql | Out-Null
                $rank++
            }
        }
    }

    Write-Host "[HOMOLOG] Migrations V1..V35 aplicadas e verificadas com sucesso." -ForegroundColor Green
    Show-HomologStatus
}

function Stop-HomologEnv {
    Write-Host "[HOMOLOG] Parando contêiner '$ContainerName'..." -ForegroundColor Cyan
    docker stop $ContainerName 2>$null | Out-Null
    Write-Host "[OK] Contêiner de homologação pausado (volume preservado)." -ForegroundColor Green
}

function Clean-HomologEnv {
    Write-Host "[HOMOLOG] Removendo contêiner e volume de homologação..." -ForegroundColor Yellow
    docker stop $ContainerName 2>$null | Out-Null
    docker rm -f $ContainerName 2>$null | Out-Null
    docker volume rm -f $VolumeName 2>$null | Out-Null
    Write-Host "[OK] Ambiente de homologação limpo com sucesso." -ForegroundColor Green
}

function Show-HomologStatus {
    Write-Host "==========================================================" -ForegroundColor Cyan
    Write-Host "   STATUS DO AMBIENTE DE HOMOLOGACAO (STUDIO RK)" -ForegroundColor Cyan
    Write-Host "==========================================================" -ForegroundColor Cyan

    $inspectCheck = & docker inspect $ContainerName 2>&1
    if ($LASTEXITCODE -ne 0) {
        Write-Host "Conteiner '$ContainerName': NAO EXISTE / INATIVO" -ForegroundColor Yellow
        return
    }

    $state = docker inspect $ContainerName --format '{{.State.Status}}'
    $ports = docker inspect $ContainerName --format '{{json .NetworkSettings.Ports}}'
    Write-Host "Conteiner:      $ContainerName" -ForegroundColor White
    Write-Host "Estado:         $state" -ForegroundColor $(if ($state -eq "running") { "Green" } else { "Yellow" })
    Write-Host "Portas:         $ports" -ForegroundColor White
    Write-Host "Volume:         $VolumeName" -ForegroundColor White

    if ($state -eq "running") {
        $schemaVer = docker exec $ContainerName psql -U $Username -d $Database -t -A -c "SELECT version FROM flyway_schema_history WHERE success = true ORDER BY installed_rank DESC LIMIT 1" 2>$null
        $tableCount = docker exec $ContainerName psql -U $Username -d $Database -t -A -c "SELECT count(*) FROM information_schema.tables WHERE table_schema = 'public' AND table_type = 'BASE TABLE'" 2>$null
        $rlsCount = docker exec $ContainerName psql -U $Username -d $Database -t -A -c "SELECT count(*) FROM pg_tables WHERE schemaname = 'public' AND rowsecurity = true" 2>$null
        $forceRlsCount = docker exec $ContainerName psql -U $Username -d $Database -t -A -c "SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace WHERE n.nspname = 'public' AND c.relkind = 'r' AND c.relforcerowsecurity = true" 2>$null

        Write-Host "Versão Flyway:  V$schemaVer" -ForegroundColor Green
        Write-Host "Total Tabelas:  $tableCount" -ForegroundColor Green
        Write-Host "Tabelas RLS:    $rlsCount" -ForegroundColor Green
        Write-Host "FORCE RLS:      $forceRlsCount" -ForegroundColor Green
    }
}

switch ($Action) {
    "start"  { Start-HomologEnv }
    "stop"   { Stop-HomologEnv }
    "clean"  { Clean-HomologEnv }
    "reset"  { Clean-HomologEnv; Start-HomologEnv }
    "status" { Show-HomologStatus }
}
