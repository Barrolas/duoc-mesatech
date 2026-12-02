# Ejecuta pruebas NIC3 y genera capturas PNG (Playwright).
# Uso: .\infra\scripts\nic3-capturas-playwright.ps1

$ErrorActionPreference = "Stop"
$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
$CapturasDir = Join-Path $RepoRoot "infra\nic3-capturas"
$MsCatalogo = Join-Path $RepoRoot "ms-catalogo"
$Evidencias = Join-Path $RepoRoot "docs\Evaluaciones\EP3\EP3 Entrega\Nicolas\Evidencias"
$Generado = Join-Path $Evidencias "generado"
New-Item -ItemType Directory -Force -Path $Generado | Out-Null

Write-Host "=== mvn test ms-catalogo ==="
Push-Location $MsCatalogo
try {
    cmd /c "mvn -q test > `"$Generado\NIC3-mvn-test.log`" 2>&1"
    if ($LASTEXITCODE -ne 0) { throw "mvn test falló con código $LASTEXITCODE" }
} finally {
    Pop-Location
}

$k01 = Join-Path $Generado "NIC3-K01-topico-prioridad-$(Get-Date -Format 'yyyy-MM-dd').txt"
$kafkaUp = (docker inspect -f '{{.State.Running}}' mesatech-kafka 2>$null) -eq "true"
if ($kafkaUp) {
    docker exec mesatech-kafka kafka-topics `
        --bootstrap-server localhost:29092 `
        --describe `
        --topic mesatech.catalogo.prioridad | Set-Content -Encoding utf8 $k01
} else {
    "Kafka local no activo (opcional K01 Docker)." | Set-Content -Encoding utf8 $k01
}

$CukeHtml = Join-Path $MsCatalogo "target\cucumber-nic3.html"
if (Test-Path $CukeHtml) {
    Copy-Item $CukeHtml (Join-Path $Generado "cucumber-nic3.html") -Force
}

Write-Host "=== Playwright capturas ==="
Push-Location $CapturasDir
if (-not (Test-Path "node_modules")) { npm install | Out-Null }
if (-not (Test-Path (Join-Path $env:USERPROFILE ".cache\ms-playwright"))) {
    npx playwright install chromium | Out-Null
}
node capturar-evidencias.mjs $RepoRoot
Pop-Location

Write-Host "Listo. PNG en: $Evidencias"