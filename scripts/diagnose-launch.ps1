# Diagnostic script to check Windows Event Log for crashes of kovian-desktop.exe
$events = Get-WinEvent -FilterHashtable @{
    LogName = 'Application'
    StartTime = (Get-Date).AddMinutes(-30)
} -ErrorAction SilentlyContinue | Where-Object {
    $_.Message -like "*kovian*" -or $_.ProviderName -like "*Application Error*" -or $_.ProviderName -like "*Windows Error Reporting*"
}

if ($events) {
    Write-Host "Found $($events.Count) relevant Application events:"
    $events | Select-Object -First 10 | ForEach-Object {
        Write-Host "-------------------------------------------"
        Write-Host "Time: $($_.TimeCreated)"
        Write-Host "Provider: $($_.ProviderName) | Level: $($_.LevelDisplayName)"
        Write-Host "Message:"
        Write-Host $_.Message
    }
} else {
    Write-Host "No crash events found in Application log in the last 30 minutes."
}
