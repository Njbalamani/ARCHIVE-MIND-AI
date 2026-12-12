param(
    [string]$Root = (Resolve-Path "$PSScriptRoot\..\..").Path
)

$ErrorActionPreference = "Stop"
$findings = New-Object System.Collections.Generic.List[string]

$excludedDirs = @('.git', 'node_modules', 'target', 'dist', '.venv', '__pycache__', '.pytest_cache', 'data')
$files = Get-ChildItem -LiteralPath $Root -Recurse -File -Force -ErrorAction SilentlyContinue |
    Where-Object {
        $relative = $_.FullName.Substring($Root.Length).TrimStart('\')
        $parts = $relative -split '[\\/]'
        -not ($parts | Where-Object { $excludedDirs -contains $_ })
    }

$patterns = @(
    @{ Name = 'Private key'; Regex = 'BEGIN (RSA|OPENSSH|EC|DSA) PRIVATE KEY' },
    @{ Name = 'AWS access key'; Regex = 'AKIA[0-9A-Z]{16}' },
    @{ Name = 'GitHub token'; Regex = 'gh[pousr]_[A-Za-z0-9]{30,}' },
    @{ Name = 'Slack token'; Regex = 'xox[baprs]-[0-9A-Za-z-]{10,}' },
    @{ Name = 'Generic secret assignment'; Regex = '(?i)(api[_-]?key|secret|token|password)\s*[:=]\s*["''][A-Za-z0-9_\-!@#$%^&*]{12,}["'']' }
)

$allowed = @(
    'ChangeMe!123',
    'archivemind-dev-secret-change-me-0123456789abcdef',
    'please-change-this-to-a-long-random-secret-32-bytes-min',
    'change-me-in-production',
    'Curator!123',
    'Archive!123',
    'Research!123',
    'Public!123'
)

foreach ($file in $files) {
    if ($file.Extension -in @('.png', '.jpg', '.jpeg', '.gif', '.webp', '.ico', '.zip', '.jar', '.class', '.pdf', '.woff', '.woff2', '.ttf')) { continue }
    $text = Get-Content -LiteralPath $file.FullName -Raw -ErrorAction SilentlyContinue
    if (-not $text) { continue }
    foreach ($pattern in $patterns) {
        foreach ($match in [regex]::Matches($text, $pattern.Regex)) {
            $value = $match.Value
            $isAllowed = $false
            foreach ($a in $allowed) { if ($value -like "*$a*") { $isAllowed = $true; break } }
            if (-not $isAllowed) {
                $relative = $file.FullName.Substring($Root.Length).TrimStart('\')
                $findings.Add(("{0}: {1}: {2}" -f $relative, $pattern.Name, $value.Substring(0, [Math]::Min(80, $value.Length))))
            }
        }
    }
}

if (Test-Path (Join-Path $Root '.env')) {
    $findings.Add('.env exists in the working tree; confirm it is git-ignored and never committed.')
}

if (Test-Path (Join-Path $Root '.git')) {
    Push-Location $Root
    try {
        $tracked = git ls-files 2>$null
        if ($tracked) {
            if ($tracked -contains '.env') { $findings.Add('.env is tracked by git.') }
            if ($tracked | Where-Object { $_ -match '(^|/)(node_modules|target|dist|\.venv)/' }) {
                $findings.Add('Build or dependency directories are tracked by git.')
            }
        }
    } finally { Pop-Location }
}

if ($findings.Count -eq 0) {
    Write-Host "Security scan passed: no obvious committed secrets or tracked artifacts." -ForegroundColor Green
    exit 0
}

Write-Host "Security scan findings:" -ForegroundColor Yellow
$findings | ForEach-Object { Write-Host ("  - {0}" -f $_) }
exit 1
