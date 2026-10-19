[CmdletBinding()]
param(
    [string]$ApiBaseUrl = "http://127.0.0.1:8080",
    [string]$WebBaseUrl = "http://127.0.0.1:3000"
)

$ErrorActionPreference = "SilentlyContinue"
$checks = @(
    @{ Name = "Database URL"; Variables = @("KOVIAN_DATABASE_URL") },
    @{ Name = "Database password"; Variables = @("KOVIAN_DATABASE_PASSWORD") },
    @{ Name = "OIDC issuer"; Variables = @("KOVIAN_OIDC_ISSUER_URI") },
    @{ Name = "API audience"; Variables = @("KOVIAN_API_AUDIENCE") },
    @{ Name = "Stripe API key"; Variables = @("KOVIAN_STRIPE_SECRET_KEY", "STRIPE_SECRET_KEY") },
    @{ Name = "Stripe webhook secret"; Variables = @("KOVIAN_STRIPE_WEBHOOK_SECRET", "STRIPE_WEBHOOK_SECRET") },
    @{ Name = "Stripe success URL"; Variables = @("KOVIAN_BILLING_SUCCESS_URL") },
    @{ Name = "Resend API key"; Variables = @("KOVIAN_EMAIL_API_KEY", "RESEND_API_KEY") },
    @{ Name = "Resend enabled flag"; Variables = @("KOVIAN_EMAIL_ENABLED") },
    @{ Name = "Gemini API key"; Variables = @("KOVIAN_GEMINI_API_KEY", "GEMINI_API_KEY") },
    @{ Name = "Gemini enabled flag"; Variables = @("KOVIAN_GEMINI_ENABLED") },
    @{ Name = "Resend sender"; Variables = @("RESEND_FROM_EMAIL", "RESEND_FROM") },
    @{ Name = "Supabase URL"; Variables = @("KOVI_SUPABASE_URL", "SUPABASE_URL") },
    @{ Name = "Supabase service key"; Variables = @("KOVI_SUPABASE_SERVICE_ROLE_KEY", "SUPABASE_SERVICE_ROLE_KEY") },
    @{ Name = "OTLP endpoint"; Variables = @("OTEL_EXPORTER_OTLP_ENDPOINT") },
    @{ Name = "PostHog project key"; Variables = @("VITE_POSTHOG_KEY", "POSTHOG_API_KEY") }
)

Write-Host "KOVIAN external integration preflight"
Write-Host "Only presence is checked; secret values are never printed."
foreach ($check in $checks) {
    $present = @($check.Variables | Where-Object {
        -not [string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($_, "Process"))
    })
    if ($present.Count -gt 0) {
        Write-Host ("[PRESENT] {0} ({1})" -f $check.Name, ($present -join ", "))
    } else {
        Write-Host ("[NOT EXPORTED] {0} - check the relevant environment or secret store" -f $check.Name)
    }
}

function Test-Endpoint([string]$Name, [string]$Url) {
    try {
        $response = Invoke-WebRequest -Uri $Url -Method Get -TimeoutSec 5 -UseBasicParsing
        Write-Host ("[HTTP {0}] {1}" -f [int]$response.StatusCode, $Name)
        return [int]$response.StatusCode -lt 500
    } catch {
        $status = 0
        if ($_.Exception.Response -and $_.Exception.Response.StatusCode) {
            $status = [int]$_.Exception.Response.StatusCode
        }
        if ($status -gt 0) {
            Write-Host ("[HTTP {0}] {1}" -f $status, $Name)
            return $status -lt 500
        }
        Write-Host ("[UNREACHABLE] {0}" -f $Name)
        return $false
    }
}

$healthOk = Test-Endpoint "API liveness" ($ApiBaseUrl.TrimEnd("/") + "/api/health")
$readyOk = Test-Endpoint "API readiness" ($ApiBaseUrl.TrimEnd("/") + "/api/health/ready")
$webOk = Test-Endpoint "Frontend" $WebBaseUrl
if (-not ($healthOk -and $readyOk -and $webOk)) {
    Write-Host "One or more local checks need attention. This script did not change services or settings."
    exit 1
}
Write-Host "Local endpoint checks passed. This does not prove external provider credentials or webhooks work."
exit 0

