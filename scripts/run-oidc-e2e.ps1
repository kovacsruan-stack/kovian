[CmdletBinding()]
param(
    [int]$StartupTimeoutSeconds = 180,
    [switch]$KeepComposeStack
)

$ErrorActionPreference = 'Stop'
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$composeFile = Join-Path $repoRoot 'docker-compose.oidc-e2e.yml'
$composeProject = 'kovian-oidc-e2e'
$apiProcess = $null
$webProcess = $null
$composeStarted = $false
$exitCode = 1
$apiLog = Join-Path $env:TEMP 'kovian-oidc-e2e-api.log'
$apiErrorLog = Join-Path $env:TEMP 'kovian-oidc-e2e-api.err.log'
$webLog = Join-Path $env:TEMP 'kovian-oidc-e2e-web.log'
$webErrorLog = Join-Path $env:TEMP 'kovian-oidc-e2e-web.err.log'

function Write-LogTail {
    param([string]$Label, [string]$Path, [int]$Lines = 80)
    Write-Output "--- $Label ($Path) ---"
    if (Test-Path $Path) { Get-Content -Path $Path -Tail $Lines }
    else { Write-Output 'Log file has not been created.' }
}

function Wait-Http {
    param(
        [Parameter(Mandatory)][string]$Uri,
        [Parameter(Mandatory)][int]$TimeoutSeconds,
        [string]$ExpectedText = ''
    )
    $deadline = [DateTime]::UtcNow.AddSeconds($TimeoutSeconds)
    while ([DateTime]::UtcNow -lt $deadline) {
        try {
            $response = Invoke-WebRequest -Uri $Uri -TimeoutSec 3 -UseBasicParsing
            if ($response.StatusCode -ge 200 -and $response.StatusCode -lt 300) {
                if ([string]::IsNullOrEmpty($ExpectedText) -or $response.Content.Contains($ExpectedText)) {
                    return $response
                }
            }
        }
        catch {}
        Start-Sleep -Seconds 2
    }
    throw "Timed out waiting for HTTP readiness: $Uri"
}

try {
    if (-not (Test-Path $composeFile)) { throw "Dedicated E2E compose file not found: $composeFile" }
    docker compose -p $composeProject -f $composeFile config --quiet
    if ($LASTEXITCODE -ne 0) { throw 'Docker Compose configuration is invalid.' }

    $ports = @(5432, 8080, 8081, 5174)
    $occupied = @(Get-NetTCPConnection -State Listen -ErrorAction SilentlyContinue | Where-Object { $ports -contains $_.LocalPort })
    if ($occupied.Count -gt 0) {
        $details = ($occupied | ForEach-Object { "$($_.LocalAddress):$($_.LocalPort) (PID $($_.OwningProcess))" }) -join ', '
        throw "Refusing to start the E2E stack because a required local port is already occupied: $details. Stop the owning service explicitly and retry."
    }

    Write-Output "Starting disposable stack '$composeProject'..."
    $composeStarted = $true
    docker compose -p $composeProject -f $composeFile up -d --wait
    if ($LASTEXITCODE -ne 0) {
        docker compose -p $composeProject -f $composeFile ps -a
        docker compose -p $composeProject -f $composeFile logs --tail 80
        throw 'Disposable PostgreSQL/Keycloak stack failed to become healthy.'
    }

    $discoveryUri = 'http://127.0.0.1:8081/realms/kovian-e2e/.well-known/openid-configuration'
    $discovery = Wait-Http -Uri $discoveryUri -TimeoutSeconds $StartupTimeoutSeconds -ExpectedText 'kovian-e2e'
    if (-not $discovery.Content.Contains('http://127.0.0.1:8081/realms/kovian-e2e')) { throw 'Keycloak discovery returned an unexpected issuer.' }

    $env:KOVIAN_DATABASE_URL = 'jdbc:postgresql://127.0.0.1:5432/kovian_e2e'
    $env:KOVIAN_DATABASE_USERNAME = 'kovian_e2e'
    $env:KOVIAN_DATABASE_PASSWORD = 'kovian_e2e_ephemeral'
    $env:KOVIAN_OIDC_ISSUER_URI = 'http://127.0.0.1:8081/realms/kovian-e2e'
    $env:KOVIAN_OIDC_AUDIENCE = 'kovian-api'
    $env:KOVIAN_WEB_ALLOWED_ORIGINS = 'http://localhost:5174'

    Write-Output 'Starting API; waiting for Flyway migrations and database readiness...'
    $apiProcess = Start-Process -FilePath 'cmd.exe' -ArgumentList @('/c', 'apps\api\mvnw.cmd -B -ntp -f apps\api\pom.xml spring-boot:run') -WorkingDirectory $repoRoot -WindowStyle Hidden -RedirectStandardOutput $apiLog -RedirectStandardError $apiErrorLog -PassThru
    $apiReady = $false
    $apiDeadline = [DateTime]::UtcNow.AddSeconds($StartupTimeoutSeconds)
    while ([DateTime]::UtcNow -lt $apiDeadline) {
        if ($apiProcess.HasExited) { break }
        try {
            $ready = Invoke-WebRequest -Uri 'http://127.0.0.1:8080/api/health/ready' -TimeoutSec 2 -UseBasicParsing
            if ($ready.StatusCode -eq 200) { $apiReady = $true; break }
        } catch {}
        Start-Sleep -Seconds 2
    }
    if (-not $apiReady) {
        Write-LogTail -Label 'API stdout' -Path $apiLog
        Write-LogTail -Label 'API stderr' -Path $apiErrorLog
        throw 'KOVIAN API did not become ready before the timeout.'
    }

    Write-Output 'Seeding test memberships only into the disposable E2E database...'
    Get-Content (Join-Path $repoRoot 'infra\oidc-e2e\seed-memberships.sql') | docker exec -i kovian-oidc-e2e-postgres-1 psql -v ON_ERROR_STOP=1 -U kovian_e2e -d kovian_e2e
    if ($LASTEXITCODE -ne 0) { throw 'Failed to seed the isolated E2E memberships.' }

    $env:VITE_KOVIAN_OIDC_AUTHORITY = 'http://127.0.0.1:8081/realms/kovian-e2e'
    $env:VITE_KOVIAN_OIDC_CLIENT_ID = 'kovian-web-e2e'
    $env:VITE_KOVIAN_API_BASE_URL = 'http://localhost:5174'
    Write-Output 'Starting Vite on the OIDC allowlisted origin...'
    $webProcess = Start-Process -FilePath 'cmd.exe' -ArgumentList @('/c', 'npm.cmd run dev -- --host 127.0.0.1 --port 5174 --strictPort') -WorkingDirectory (Join-Path $repoRoot 'apps\web') -WindowStyle Hidden -RedirectStandardOutput $webLog -RedirectStandardError $webErrorLog -PassThru
    try { $null = Wait-Http -Uri 'http://127.0.0.1:5174/' -TimeoutSeconds 60 }
    catch {
        Write-LogTail -Label 'Web stdout' -Path $webLog -Lines 60
        Write-LogTail -Label 'Web stderr' -Path $webErrorLog -Lines 60
        throw
    }

    Write-Output 'Running authenticated browser E2E (OIDC login, tenant isolation, workspace creation and idempotency)...'
    Push-Location $repoRoot
    try {
        node tests/oidc-authenticated-browser-e2e.mjs
        $exitCode = $LASTEXITCODE
    }
    finally { Pop-Location }

    if ($exitCode -ne 0) {
        Write-LogTail -Label 'API stdout' -Path $apiLog -Lines 100
        Write-LogTail -Label 'API stderr' -Path $apiErrorLog -Lines 80
        Write-LogTail -Label 'Web stdout' -Path $webLog -Lines 80
        Write-LogTail -Label 'Web stderr' -Path $webErrorLog -Lines 60
    }
}
catch {
    Write-Output ("OIDC E2E failed: " + $_.Exception.Message)
    $exitCode = 1
}
finally {
    foreach ($process in @($webProcess, $apiProcess)) {
        if ($null -ne $process) {
            try {
                if (-not $process.HasExited) { & taskkill.exe /PID $process.Id /T /F 2>$null | Out-Null }
            } catch {}
        }
    }

    if ($composeStarted -and -not $KeepComposeStack) {
        docker compose -p $composeProject -f $composeFile down --remove-orphans
        if ($LASTEXITCODE -ne 0) {
            Write-Output 'Warning: Compose cleanup reported an error; inspect only the dedicated kovian-oidc-e2e project.'
            if ($exitCode -eq 0) { $exitCode = 1 }
        }
        else { Write-Output 'Disposable E2E containers and network removed.' }
    }
    elseif ($KeepComposeStack) {
        Write-Output 'KeepComposeStack selected; only this dedicated test stack was left running.'
    }
}
exit $exitCode
