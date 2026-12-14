# Genera artefactos NIC3 para ms-catalogo (tests Maven + tópico K01 si Kafka local está arriba).
# Uso: .\infra\scripts\nic3-generar-evidencias.ps1

$ErrorActionPreference = "Stop"
$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
$EvidenciasDir = Join-Path $RepoRoot "docs\Evaluaciones\EP3\EP3 Entrega\Nicolas\Evidencias"
$SalidaDir = Join-Path $EvidenciasDir "generado"
$Timestamp = Get-Date -Format "yyyy-MM-dd_HHmm"

New-Item -ItemType Directory -Force -Path $SalidaDir | Out-Null

$reporte = Join-Path $SalidaDir "NIC3-reporte-$Timestamp.txt"
"" | Set-Content $reporte -Encoding UTF8

function Agregar-Linea($texto) {
    Add-Content -Path $reporte -Value $texto -Encoding UTF8
    Write-Host $texto
}

Agregar-Linea "=== NIC3 evidencias automatizadas ms-catalogo ==="
Agregar-Linea "Fecha: $(Get-Date -Format o)"
Agregar-Linea ""

Push-Location $RepoRoot
try {
    Agregar-Linea "--- Maven test (JUnit + Cucumber Gherkin NIC3) ---"
    $logTest = Join-Path $SalidaDir "NIC3-K02-K06-mvn-test-$Timestamp.log"
    Push-Location (Join-Path $RepoRoot "ms-catalogo")
    try {
        & mvn -q test 2>&1 | Tee-Object -FilePath $logTest
    } finally {
        Pop-Location
    }
    $exit = $LASTEXITCODE
    Agregar-Linea "mvn test exit code: $exit"
    if ($exit -ne 0) {
        Agregar-Linea "ERROR: corrija fallos en ms-catalogo antes de capturas finales."
        exit $exit
    }

    Agregar-Linea ""
    Agregar-Linea "--- NIC3-K01 tópico 3 particiones (requiere Kafka local Docker) ---"
    $k01 = Join-Path $SalidaDir "NIC3-K01-topico-prioridad-$Timestamp.txt"
    $containerRunning = (docker inspect -f '{{.State.Running}}' mesatech-kafka 2>$null) -eq "true"
    if ($containerRunning) {
        docker exec mesatech-kafka kafka-topics `
            --bootstrap-server localhost:29092 `
            --describe `
            --topic mesatech.catalogo.prioridad 2>&1 | Tee-Object -FilePath $k01
        Agregar-Linea "K01: ver $k01"
    } else {
        $msg = "Kafka local no está en ejecución. Para K01: docker compose -f infra/kafka/compose.yaml up -d; luego .\infra\kafka\crear-topicos-ep3.ps1"
        $msg | Set-Content $k01 -Encoding UTF8
        Agregar-Linea $msg
    }

    Agregar-Linea ""
    Agregar-Linea "Artefactos en: $SalidaDir"
    Agregar-Linea "- Reporte: $reporte"
    Agregar-Linea "- Log tests: $logTest"
    $cucumberHtml = Join-Path $RepoRoot "ms-catalogo\target\cucumber-nic3.html"
    if (Test-Path $cucumberHtml) {
        $destHtml = Join-Path $SalidaDir "cucumber-nic3-$Timestamp.html"
        Copy-Item $cucumberHtml $destHtml
        Agregar-Linea "- Reporte Cucumber: $destHtml"
    }
    Agregar-Linea ""
    Agregar-Linea "Capturas manuales recomendadas (cloud, si la pauta exige AWS):"
    Agregar-Linea "- K02: tail ms-catalogo.log tras PUT /v1/catalogo/prioridades/{id} en EC2 A"
    Agregar-Linea "- K04: fila auditoria_prioridad en RDS tras consumo"
}
finally {
    Pop-Location
}

Write-Host ""
Write-Host "Listo. Revise $reporte"