$ErrorActionPreference = "Stop"
$launcher = "D:\GitHub\kovian\dev\local\run-sync-hidden.vbs"
$TaskName = "KOVIAN Git Sync"
$action = New-ScheduledTaskAction -Execute "wscript.exe" -Argument ('"' + $launcher + '"')
$trigger = New-ScheduledTaskTrigger -Once -At (Get-Date).AddMinutes(1) -RepetitionInterval (New-TimeSpan -Minutes 1) -RepetitionDuration (New-TimeSpan -Days 3650)
Register-ScheduledTask -TaskName $TaskName -Action $action -Trigger $trigger -Description "Safely fast-forward clean KOVIAN repositories every minute." -Force
Write-Host "KOVIAN Git Sync installed silently."