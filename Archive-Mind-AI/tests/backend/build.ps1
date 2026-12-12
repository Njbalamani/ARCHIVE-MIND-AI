param([string]$Root = (Resolve-Path "$PSScriptRoot\..\..").Path)

$ErrorActionPreference = "Stop"
Set-Location (Join-Path $Root 'backend')
if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    Write-Host "Maven is not on PATH. Install Maven 3.9+ or add mvn.cmd to PATH." -ForegroundColor Red
    exit 1
}
Write-Host "Building backend (tests skipped for fast verification)..." -ForegroundColor Cyan
mvn -q -DskipTests package
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Write-Host "Backend build passed." -ForegroundColor Green
