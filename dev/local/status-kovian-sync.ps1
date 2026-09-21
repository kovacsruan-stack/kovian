$TaskName = "KOVIAN Git Sync"
$task = Get-ScheduledTask -TaskName $TaskName -ErrorAction SilentlyContinue
if (-not $task) { Write-Host "KOVIAN Git Sync: NOT INSTALLED"; exit 0 }
$info = Get-ScheduledTaskInfo -TaskName $TaskName
Write-Host "KOVIAN Git Sync: INSTALLED"
Write-Host "State: $($task.State)"
Write-Host "Last run: $($info.LastRunTime)"
Write-Host "Last result: $($info.LastTaskResult)"
Write-Host "Next run: $($info.NextRunTime)"
