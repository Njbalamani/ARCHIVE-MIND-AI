param(
    [int]$BackendPort = 18090,
    [int]$AiPort = 8011,
    [int]$FrontendPort = 5173
)

$ErrorActionPreference = "Stop"
$root = Resolve-Path "$PSScriptRoot\.."
$logs = Join-Path $env:TEMP "archivemind-logs"
New-Item -ItemType Directory -Force -Path $logs | Out-Null

function Start-Service-Process {
    param([string]$Name, [string]$File, [string[]]$Arguments, [string]$WorkingDirectory)
    $out = Join-Path $logs "$Name.out.log"
    $err = Join-Path $logs "$Name.err.log"
    $p = Start-Process -FilePath $File -ArgumentList $Arguments -WorkingDirectory $WorkingDirectory `
        -RedirectStandardOutput $out -RedirectStandardError $err -PassThru -WindowStyle Hidden
    Write-Host ("Started {0} (PID {1}) -> {2}" -f $Name, $p.Id, $out) -ForegroundColor Green
    return $p
}

$aiDir = Join-Path $root 'ai-engine'
$python = Join-Path $aiDir '.venv\Scripts\python.exe'
if (-not (Test-Path $python)) { $python = 'python' }
Start-Service-Process -Name 'ai' -File $python `
    -Arguments @('-m','uvicorn','app.main:app','--host','127.0.0.1','--port',"$AiPort") `
    -WorkingDirectory $aiDir | Out-Null

$backendDir = Join-Path $root 'backend'
$env:ARCHIVEMIND_AI_URL = "http://127.0.0.1:$AiPort"
$env:SERVER_PORT = "$BackendPort"
Start-Service-Process -Name 'backend' -File 'mvn' `
    -Arguments @('spring-boot:run','-q',"-Dspring-boot.run.arguments=--server.port=$BackendPort --archivemind.ai.base-url=http://127.0.0.1:$AiPort") `
    -WorkingDirectory $backendDir | Out-Null

$frontendDir = Join-Path $root 'frontend'
$npm = 'npm.cmd'
Start-Service-Process -Name 'frontend' -File $npm `
    -Arguments @('run','dev','--','--host','127.0.0.1','--port',"$FrontendPort") `
    -WorkingDirectory $frontendDir | Out-Null

Write-Host ""
Write-Host ("Frontend: http://127.0.0.1:{0}" -f $FrontendPort)
Write-Host ("Backend:  http://127.0.0.1:{0}" -f $BackendPort)
Write-Host ("AI:       http://127.0.0.1:{0}" -f $AiPort)
Write-Host ("Logs:     {0}" -f $logs)
Write-Host "Use scripts\stop-all.ps1 to stop node/mvn/python processes started here."

