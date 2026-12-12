param([string]$Root = (Resolve-Path "$PSScriptRoot\..\..").Path)

$ErrorActionPreference = "Stop"
Set-Location (Join-Path $Root 'ai-engine')
$python = Join-Path (Get-Location) '.venv\Scripts\python.exe'
if (-not (Test-Path $python)) { $python = 'python' }
Write-Host "Running AI engine tests..." -ForegroundColor Cyan
& $python -m pytest -q
exit $LASTEXITCODE
