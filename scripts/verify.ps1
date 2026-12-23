$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
. (Join-Path $PSScriptRoot 'env.ps1')

Push-Location (Join-Path $repoRoot 'backend')
try {
    .\mvnw.cmd -B verify
    if ($LASTEXITCODE -ne 0) { throw "Backend verify failed" }
} finally {
    Pop-Location
}

Push-Location (Join-Path $repoRoot 'frontend')
try {
    if (Test-Path 'package-lock.json') {
        npm ci
        if ($LASTEXITCODE -ne 0) { throw "Frontend npm ci failed" }
    }
    npm run build
    if ($LASTEXITCODE -ne 0) { throw "Frontend build failed" }
} finally {
    Pop-Location
}

Write-Host "PASS: verify completed."
