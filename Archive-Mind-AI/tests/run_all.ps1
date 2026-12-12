param([string]$Root = (Resolve-Path "$PSScriptRoot\..").Path)

$ErrorActionPreference = "Continue"
$failed = 0

function Run-Step([string]$Name, [scriptblock]$Action) {
    Write-Host ""
    Write-Host ("=== {0} ===" -f $Name) -ForegroundColor Cyan
    & $Action
    if ($LASTEXITCODE -ne 0 -and $null -ne $LASTEXITCODE) {
        Write-Host ("{0} failed with exit code {1}" -f $Name, $LASTEXITCODE) -ForegroundColor Red
        $script:failed++
    }
}

Run-Step "AI tests" { & (Join-Path $Root 'tests\ai\pytest.ps1') -Root $Root }
Run-Step "Security scan" { & (Join-Path $Root 'tests\security\check_no_secrets.ps1') -Root $Root }
Run-Step "Frontend build" { & (Join-Path $Root 'tests\frontend\build.ps1') -Root $Root }
Run-Step "Backend build" { & (Join-Path $Root 'tests\backend\build.ps1') -Root $Root }

Write-Host ""
Write-Host "Integration and document-processing checks need a running backend." -ForegroundColor Yellow
Write-Host "Run them separately:" -ForegroundColor Yellow
Write-Host "  tests\integration\smoke.ps1" -ForegroundColor Yellow
Write-Host "  tests\document-processing\ingest_integrity.ps1" -ForegroundColor Yellow

if ($failed -gt 0) {
    Write-Host ("{0} step(s) failed." -f $failed) -ForegroundColor Red
    exit 1
}
Write-Host "Static verification steps passed." -ForegroundColor Green
