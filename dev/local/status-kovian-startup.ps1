$task = Get-ScheduledTask -TaskName "KOVIAN Ecosystem Startup" -ErrorAction SilentlyContinue
if(-not $task){Write-Host "KOVIAN Ecosystem Startup: NOT INSTALLED"; exit 0}
$info=Get-ScheduledTaskInfo -TaskName "KOVIAN Ecosystem Startup"
Write-Host "KOVIAN Ecosystem Startup: INSTALLED"
Write-Host "State: $($task.State)"
Write-Host "Last run: $($info.LastRunTime)"
Write-Host "Last result: $($info.LastTaskResult)"
