$ErrorActionPreference = 'Continue'
$repoRoot = Split-Path -Parent $PSScriptRoot
$results = @()

function Run-Check {
    param(
        [string]$Name,
        [string]$WorkingDir,
        [scriptblock]$Action
    )
    Write-Host "`n=== $Name ===" -ForegroundColor Cyan
    Push-Location $WorkingDir
    $ok = $false
    try {
        & $Action
        if ($LASTEXITCODE -eq 0) {
            $ok = $true
        }
    } catch {
        Write-Host $_.Exception.Message -ForegroundColor Red
        $ok = $false
    } finally {
        Pop-Location
    }
    $script:results += [PSCustomObject]@{
        Step   = $Name
        Status = if ($ok) { 'PASS' } else { 'FAIL' }
    }
    return $ok
}

try {
    . (Join-Path $PSScriptRoot 'env.ps1')
} catch {
    Write-Host $_.Exception.Message -ForegroundColor Red
    exit 1
}

$backendDir = Join-Path $repoRoot 'backend'
$frontendDir = Join-Path $repoRoot 'frontend'

[void](Run-Check 'Backend: mvnw verify' $backendDir { .\mvnw.cmd -B verify })
[void](Run-Check 'Frontend: npm ci' $frontendDir { npm ci })
[void](Run-Check 'Frontend: lint' $frontendDir { npm run lint })
[void](Run-Check 'Frontend: test' $frontendDir { npm test })
[void](Run-Check 'Frontend: build' $frontendDir { npm run build })

Write-Host "`n=== Verification Summary ===" -ForegroundColor Cyan
$results | Format-Table -AutoSize

$failed = $results | Where-Object { $_.Status -ne 'PASS' }
if ($failed) {
    Write-Host "RESULT: FAIL" -ForegroundColor Red
    exit 1
}
Write-Host "RESULT: PASS" -ForegroundColor Green
exit 0
