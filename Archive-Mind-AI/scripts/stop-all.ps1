param(
    [int]$BackendPort = 18090,
    [int]$AiPort = 8011,
    [int]$FrontendPort = 5173
)

$ErrorActionPreference = "Continue"

function Stop-ByPort {
    param([int]$Port, [string]$Name)
    $connections = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
    foreach ($c in $connections) {
        try {
            Stop-Process -Id $c.OwningProcess -Force -ErrorAction Stop
            Write-Host ("Stopped {0} on port {1} (PID {2})" -f $Name, $Port, $c.OwningProcess) -ForegroundColor Yellow
        } catch {
            Write-Host ("Could not stop PID {0} on port {1}" -f $c.OwningProcess, $Port) -ForegroundColor Red
        }
    }
}

Stop-ByPort -Port $FrontendPort -Name 'frontend'
Stop-ByPort -Port $BackendPort -Name 'backend'
Stop-ByPort -Port $AiPort -Name 'ai-engine'

