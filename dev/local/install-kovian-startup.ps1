$ErrorActionPreference = "Stop"
$launcher = "D:\GitHub\kovian\dev\local\run-startup-hidden.vbs"
$taskName = "KOVIAN Ecosystem Startup"
$action = New-ScheduledTaskAction -Execute "wscript.exe" -Argument ('"' + $launcher + '"')
$trigger = New-ScheduledTaskTrigger -AtLogOn
Register-ScheduledTask -TaskName $taskName -Action $action -Trigger $trigger -Description "Starts the KOVIAN local Docker ecosystem after Docker Engine is ready." -Force
Write-Host "KOVIAN Ecosystem Startup installed silently."