[CmdletBinding()]
param(
  [string]$WorkspaceRoot = (Split-Path -Parent $PSScriptRoot)
)

$ErrorActionPreference = 'Stop'
$centralRoot = [System.IO.Path]::GetFullPath($WorkspaceRoot)
$workspaceParent = Split-Path -Parent $centralRoot

$canonicalLogo = Join-Path $centralRoot 'products/design-system/kovian-logo.svg'
$canonicalTokens = Join-Path $centralRoot 'products/design-system/tokens.css'

$checks = @(
  @{ Label = 'KOVIAN Fitness logo'; Path = Join-Path $workspaceParent 'kovian-fitness/frontend/public/kovian-logo.svg'; Canonical = $canonicalLogo },
  @{ Label = 'KOVIAN Finance logo'; Path = Join-Path $workspaceParent 'kovian-finance/frontend/public/kovian-logo.svg'; Canonical = $canonicalLogo },
  @{ Label = 'KOVI AI logo'; Path = Join-Path $workspaceParent 'kovi-ai/frontend/public/kovian-logo.svg'; Canonical = $canonicalLogo },
  @{ Label = 'KOVIAN Gestão logo'; Path = Join-Path $centralRoot 'products/kovian-gestao/public/kovian-logo.svg'; Canonical = $canonicalLogo },
  @{ Label = 'KOVIAN Fitness tokens'; Path = Join-Path $workspaceParent 'kovian-fitness/frontend/src/styles/kovian-tokens.css'; Canonical = $canonicalTokens },
  @{ Label = 'KOVIAN Finance tokens'; Path = Join-Path $workspaceParent 'kovian-finance/frontend/src/styles/kovian-tokens.css'; Canonical = $canonicalTokens },
  @{ Label = 'KOVI AI tokens'; Path = Join-Path $workspaceParent 'kovi-ai/frontend/src/styles/kovian-tokens.css'; Canonical = $canonicalTokens },
  @{ Label = 'KOVIAN Gestão tokens'; Path = Join-Path $centralRoot 'products/kovian-gestao/src/styles/kovian-tokens.css'; Canonical = $canonicalTokens }
)

$failed = $false
foreach ($check in $checks) {
  if (-not (Test-Path -LiteralPath $check.Canonical -PathType Leaf)) {
    Write-Error "Canonical asset missing: $($check.Canonical)"
    exit 2
  }
  if (-not (Test-Path -LiteralPath $check.Path -PathType Leaf)) {
    Write-Host "[MISSING] $($check.Label): $($check.Path)" -ForegroundColor Red
    $failed = $true
    continue
  }

  $expected = (Get-FileHash -LiteralPath $check.Canonical -Algorithm SHA256).Hash
  $actual = (Get-FileHash -LiteralPath $check.Path -Algorithm SHA256).Hash
  if ($expected -eq $actual) {
    Write-Host "[OK] $($check.Label)" -ForegroundColor Green
  } else {
    Write-Host "[DIFF] $($check.Label) differs from canonical source" -ForegroundColor Red
    $failed = $true
  }
}

if ($failed) {
  Write-Error 'KOVIAN ecosystem asset parity failed. Copy the canonical file; do not recreate or edit it.'
  exit 1
}

Write-Host 'KOVIAN ecosystem logo and token parity verified.' -ForegroundColor Green
