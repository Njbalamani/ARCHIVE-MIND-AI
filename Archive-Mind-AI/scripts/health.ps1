param(
    [int]$BackendPort = 18090,
    [int]$AiPort = 8011,
    [int]$FrontendPort = 5173
)

$ErrorActionPreference = "Continue"

function Show-Health([string]$Name, [string]$Uri) {
    try {
        $r = Invoke-RestMethod -Uri $Uri -TimeoutSec 5
        Write-Host ("PASS  {0}  {1}" -f $Name, ($r | ConvertTo-Json -Compress -Depth 4)) -ForegroundColor Green
    } catch {
        Write-Host ("FAIL  {0}  {1}" -f $Name, $_.Exception.Message) -ForegroundColor Red
    }
}

Show-Health 'backend' "http://127.0.0.1:$BackendPort/api/system/health"
Show-Health 'ai-engine' "http://127.0.0.1:$AiPort/health"

try {
    $fe = Invoke-WebRequest -Uri "http://127.0.0.1:$FrontendPort/" -TimeoutSec 5 -UseBasicParsing
    Write-Host ("PASS  frontend  HTTP {0}" -f $fe.StatusCode) -ForegroundColor Green
} catch {
    Write-Host ("FAIL  frontend  {0}" -f $_.Exception.Message) -ForegroundColor Red
}

