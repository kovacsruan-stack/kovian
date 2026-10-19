param(
    [Parameter(Mandatory = $false)]
    [string]$ApiBaseUrl = "http://localhost:8080",

    [Parameter(Mandatory = $false)]
    [string]$Email = "kovacsruan@gmail.com",

    [Parameter(Mandatory = $false)]
    [string]$DisplayName = "Ruan Kovacs"
)

$ErrorActionPreference = "Stop"

$statusEndpoint = ($ApiBaseUrl.TrimEnd("/")) + "/api/admin/auth/status"
$statusResponse = Invoke-RestMethod -Method Get -Uri $statusEndpoint
if ($statusResponse.initialized) {
    Write-Host "O primeiro PLATFORM_ADMIN já está configurado neste ambiente. Acesse /admin/login para entrar." -ForegroundColor Yellow
    exit 0
}

$bootstrapToken = $env:KOVIAN_PLATFORM_ADMIN_BOOTSTRAP_TOKEN
if ($statusResponse.bootstrapTokenRequired -and [string]::IsNullOrWhiteSpace($bootstrapToken)) {
    $secureBootstrap = Read-Host "Informe o KOVIAN_PLATFORM_ADMIN_BOOTSTRAP_TOKEN configurado no servidor" -AsSecureString
    $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secureBootstrap)
    try {
        $bootstrapToken = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr)
    } finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    }
}

$securePassword = Read-Host "Defina a senha forte do primeiro PLATFORM_ADMIN (mín. 12 caracteres, maiúscula, minúscula, número e símbolo)" -AsSecureString
$pwdBstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePassword)
try {
    $plainPassword = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pwdBstr)
    $payload = @{
        bootstrapToken = $bootstrapToken
        email          = $Email.Trim()
        displayName    = $DisplayName.Trim()
        password       = $plainPassword
    } | ConvertTo-Json -Depth 3

    $endpoint = ($ApiBaseUrl.TrimEnd("/")) + "/api/admin/auth/bootstrap"
    $response = Invoke-RestMethod -Method Post -Uri $endpoint -ContentType "application/json; charset=utf-8" -Body $payload
    Write-Host "Primeiro PLATFORM_ADMIN provisionado com sucesso!" -ForegroundColor Green
    Write-Host "ID: $($response.admin.id) | E-mail: $($response.admin.email) | Role: $($response.admin.role)"
} finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pwdBstr)
}
