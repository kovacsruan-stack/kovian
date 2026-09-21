$ErrorActionPreference = "Stop"
$script = "D:\GitHub\kovian\dev\local\start-kovian-on-login.ps1"
$taskName = "KOVIAN Ecosystem Startup"
$action = New-ScheduledTaskAction -Execute "powershell.exe" -Argument "-NoProfile -NonInteractive -ExecutionPolicy Bypass -WindowStyle Hidden -File `"$script`""
$trigger = New-ScheduledTaskTrigger -AtLogOn
Register-ScheduledTask -TaskName $taskName -Action $action -Trigger $trigger -Description "Starts the KOVIAN local Docker ecosystem after Docker Engine is ready." -Force
Write-Host "KOVIAN Ecosystem Startup installed."
