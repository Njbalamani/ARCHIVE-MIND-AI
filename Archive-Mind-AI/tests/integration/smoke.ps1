param(
    [string]$BaseUrl = "http://127.0.0.1:18090",
    [string]$Username = "admin",
    [string]$Password = "ChangeMe!123",
    [string]$AiUrl = "http://127.0.0.1:8011"
)

$ErrorActionPreference = "Stop"
$script:Failures = 0

function Check([string]$Name, [scriptblock]$Test) {
    try {
        $result = & $Test
        Write-Host ("PASS  {0}" -f $Name) -ForegroundColor Green
        return $result
    } catch {
        $script:Failures++
        Write-Host ("FAIL  {0}: {1}" -f $Name, $_.Exception.Message) -ForegroundColor Red
        return $null
    }
}

Write-Host "ArchiveMind AI integration smoke test" -ForegroundColor Cyan
Write-Host ("Base URL: {0}" -f $BaseUrl)

$health = Check "system health" { Invoke-RestMethod -Uri "$BaseUrl/api/system/health" -TimeoutSec 15 }
$login = Check "admin login" {
    $body = @{ username = $Username; password = $Password } | ConvertTo-Json
    Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/auth/login" -ContentType "application/json" -Body $body -TimeoutSec 15
}
if (-not $login) { Write-Host "Cannot continue without a token." -ForegroundColor Red; exit 1 }
$headers = @{ Authorization = "Bearer $($login.token)" }

$collections = Check "collections" { Invoke-RestMethod -Uri "$BaseUrl/api/collections" -Headers $headers -TimeoutSec 15 }
$artifacts = Check "artifacts" { Invoke-RestMethod -Uri "$BaseUrl/api/artifacts?size=5" -Headers $headers -TimeoutSec 15 }
$timeline = Check "timeline" { Invoke-RestMethod -Uri "$BaseUrl/api/timeline" -Headers $headers -TimeoutSec 15 }
$overview = Check "analytics overview" { Invoke-RestMethod -Uri "$BaseUrl/api/analytics/overview" -Headers $headers -TimeoutSec 15 }
$preservation = Check "preservation summary" { Invoke-RestMethod -Uri "$BaseUrl/api/preservation/summary" -Headers $headers -TimeoutSec 15 }
$search = Check "full-text search" { Invoke-RestMethod -Uri "$BaseUrl/api/search?q=archive&mode=fulltext" -Headers $headers -TimeoutSec 15 }
$semantic = Check "semantic search" { Invoke-RestMethod -Uri "$BaseUrl/api/search?q=heritage&mode=semantic" -Headers $headers -TimeoutSec 20 }
$users = Check "admin users" { Invoke-RestMethod -Uri "$BaseUrl/api/admin/users" -Headers $headers -TimeoutSec 15 }

$firstArtifact = $null
if ($artifacts -and $artifacts.content -and $artifacts.content.Count -gt 0) {
    $firstArtifact = $artifacts.content[0]
}
if ($firstArtifact) {
    $assets = Check "artifact assets" { Invoke-RestMethod -Uri "$BaseUrl/api/artifacts/$($firstArtifact.id)/assets" -Headers $headers -TimeoutSec 15 }
    if ($assets -and $assets.Count -gt 0) {
        Check "document workspace" { Invoke-RestMethod -Uri "$BaseUrl/api/assets/$($assets[0].id)/workspace" -Headers $headers -TimeoutSec 20 } | Out-Null
        Check "integrity check" { Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/assets/$($assets[0].id)/integrity-check" -Headers $headers -TimeoutSec 20 } | Out-Null
    }
}

Check "AI engine health" { Invoke-RestMethod -Uri "$AiUrl/health" -TimeoutSec 10 } | Out-Null

Write-Host ""
Write-Host ("Collections: {0}  Artifacts: {1}  Timeline: {2}  Users: {3}" -f `
    $(if ($collections) { $collections.Count } else { "n/a" }), `
    $(if ($artifacts) { $artifacts.totalElements } else { "n/a" }), `
    $(if ($timeline) { $timeline.Count } else { "n/a" }), `
    $(if ($users) { $users.Count } else { "n/a" }))
Write-Host ("Preservation: {0}" -f $(if ($preservation) { $preservation.status } else { "n/a" }))
Write-Host ("Search results: fulltext={0} semantic={1}" -f `
    $(if ($search) { $search.results.Count } else { "n/a" }), `
    $(if ($semantic) { $semantic.results.Count } else { "n/a" }))

if ($script:Failures -gt 0) {
    Write-Host ("{0} check(s) failed." -f $script:Failures) -ForegroundColor Red
    exit 1
}
Write-Host "All integration checks passed." -ForegroundColor Green

