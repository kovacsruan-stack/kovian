$TaskName = "KOVIAN Git Sync"
Unregister-ScheduledTask -TaskName $TaskName -Confirm:$false -ErrorAction SilentlyContinue
Write-Host "KOVIAN Git Sync removed."
