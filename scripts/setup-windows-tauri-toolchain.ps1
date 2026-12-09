[CmdletBinding()]
param(
    [switch]$Install
)

$ErrorActionPreference = 'Stop'

$cargoCmd = Get-Command cargo -ErrorAction SilentlyContinue
$rustcCmd = Get-Command rustc -ErrorAction SilentlyContinue
$vswherePath = "C:\Program Files (x86)\Microsoft Visual Studio\Installer\vswhere.exe"
$vcToolsPath = $null
if (Test-Path -LiteralPath $vswherePath) {
    $vcToolsPath = & $vswherePath -products * -requires Microsoft.VisualStudio.Component.VC.Tools.x86.x64 -property installationPath
}

$status = [pscustomobject]@{
    CargoInstalled      = ($null -ne $cargoCmd)
    CargoPath           = if ($cargoCmd) { $cargoCmd.Source } else { $null }
    RustcInstalled      = ($null -ne $rustcCmd)
    MsvcCppToolsPresent = (-not [string]::IsNullOrWhiteSpace($vcToolsPath))
    MsvcInstallPath     = $vcToolsPath
    ReadyForTauriBuild  = (($null -ne $cargoCmd) -and ($null -ne $rustcCmd) -and (-not [string]::IsNullOrWhiteSpace($vcToolsPath)))
}

if (-not $Install) {
    return $status
}

if (-not $status.MsvcCppToolsPresent) {
    Write-Host "Installing Microsoft Visual Studio 2022 C++ Build Tools via winget..."
    winget install --id Microsoft.VisualStudio.2022.BuildTools --exact --silent --override "--wait --passive --add Microsoft.VisualStudio.Workload.VCTools --includeRecommended"
}

if (-not $status.CargoInstalled) {
    Write-Host "Installing Rustup (stable-x86_64-pc-windows-msvc) via winget..."
    winget install --id Rustlang.Rustup --exact --silent
}

return $status
