$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
Push-Location $repoRoot
try {
    docker compose up -d db
    if ($LASTEXITCODE -ne 0) { throw "docker compose up failed" }

    Write-Host "Waiting for acme-db to become healthy..."
    $attempts = 0
    do {
        Start-Sleep -Seconds 2
        $status = docker inspect --format "{{.State.Health.Status}}" acme-db 2>$null
        $attempts++
    } while ($status -ne 'healthy' -and $attempts -lt 30)

    if ($status -ne 'healthy') {
        throw "acme-db did not become healthy (status: $status)"
    }
    Write-Host "acme-db is healthy on localhost:5433."
} finally {
    Pop-Location
}
