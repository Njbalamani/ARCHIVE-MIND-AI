param([string]$Root = (Resolve-Path "$PSScriptRoot\..\..").Path)

$ErrorActionPreference = "Stop"
Set-Location (Join-Path $Root 'frontend')
$npm = 'npm'
if (Get-Command npm.cmd -ErrorAction SilentlyContinue) { $npm = 'npm.cmd' }
Write-Host "Installing frontend dependencies if needed..." -ForegroundColor Cyan
if (-not (Test-Path 'node_modules')) { & $npm install; if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE } }
Write-Host "Building frontend..." -ForegroundColor Cyan
& $npm run build
exit $LASTEXITCODE
