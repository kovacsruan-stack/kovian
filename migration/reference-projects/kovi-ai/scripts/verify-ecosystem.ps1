$ErrorActionPreference = "Stop"
$checks = @(
  @{ Name = "KOVI AI"; Url = "http://localhost:3003/health" },
  @{ Name = "Fitness"; Url = "http://localhost:8081/actuator/health" },
  @{ Name = "Finance"; Url = "http://localhost:8082/actuator/health" },
  @{ Name = "Fitness Web"; Url = "http://localhost:5173" },
  @{ Name = "Finance Web"; Url = "http://localhost:5174" }
)
foreach ($check in $checks) {
  try {
    $r = Invoke-WebRequest -Uri $check.Url -UseBasicParsing -TimeoutSec 10
    Write-Host ("[OK] {0} -> HTTP {1}" -f $check.Name, $r.StatusCode)
  } catch {
    Write-Host ("[FAIL] {0} -> {1}" -f $check.Name, $_.Exception.Message)
    exit 1
  }
}
