$ErrorActionPreference = "Stop"
$Script = Join-Path $PSScriptRoot "sync-kovian.ps1"
$TaskName = "KOVIAN Git Sync"
$action = New-ScheduledTaskAction -Execute "powershell.exe" -Argument "-NoProfile -ExecutionPolicy Bypass -File `"$Script`""
$trigger = New-ScheduledTaskTrigger -Once -At (Get-Date).AddMinutes(1) -RepetitionInterval (New-TimeSpan -Minutes 1) -RepetitionDuration (New-TimeSpan -Days 3650)
Register-ScheduledTask -TaskName $TaskName -Action $action -Trigger $trigger -Description "Safely fast-forward clean KOVIAN repositories every minute." -Force
Write-Host "KOVIAN Git Sync installed. It runs every minute."
