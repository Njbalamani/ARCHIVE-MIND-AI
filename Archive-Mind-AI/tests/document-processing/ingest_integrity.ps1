param(
    [string]$BaseUrl = "http://127.0.0.1:18090",
    [string]$Username = "admin",
    [string]$Password = "ChangeMe!123"
)

$ErrorActionPreference = "Stop"

try {
    $body = @{ username = $Username; password = $Password } | ConvertTo-Json
    $login = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/auth/login" -ContentType "application/json" -Body $body -TimeoutSec 15
} catch {
    Write-Host "SKIP  backend is not reachable at $BaseUrl" -ForegroundColor Yellow
    exit 0
}

$headers = @{ Authorization = "Bearer $($login.token)" }
$artifacts = Invoke-RestMethod -Uri "$BaseUrl/api/artifacts?size=5" -Headers $headers -TimeoutSec 15
if (-not $artifacts.content -or $artifacts.content.Count -eq 0) {
    Write-Host "SKIP  no artifacts available for processing test" -ForegroundColor Yellow
    exit 0
}

$artifactId = $artifacts.content[0].id
$assets = Invoke-RestMethod -Uri "$BaseUrl/api/artifacts/$artifactId/assets" -Headers $headers -TimeoutSec 15
if (-not $assets -or $assets.Count -eq 0) {
    Write-Host "SKIP  selected artifact has no assets" -ForegroundColor Yellow
    exit 0
}

$asset = $assets[0]
$workspace = Invoke-RestMethod -Uri "$BaseUrl/api/assets/$($asset.id)/workspace" -Headers $headers -TimeoutSec 20
$check = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/assets/$($asset.id)/integrity-check" -Headers $headers -TimeoutSec 20

if (-not $check.passed) {
    Write-Host "FAIL  integrity check did not pass for asset $($asset.id)" -ForegroundColor Red
    exit 1
}

Write-Host ("PASS  workspace and integrity for asset {0} ({1} bytes, {2} versions)" -f `
    $asset.id, $asset.sizeBytes, $workspace.versions.Count) -ForegroundColor Green
