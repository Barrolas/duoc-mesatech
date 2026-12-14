# NIC3 — ejecución automática (JUnit + Cucumber)

## Comandos

**Un solo paso (tests + capturas PNG Playwright):**

```powershell
.\infra\scripts\nic3-capturas-playwright.ps1
```

Salida: `Nicolas/Evidencias/*.png` y `Nicolas/Evidencias/generado/`

O manual:

```powershell
cd ms-catalogo
mvn test
cd ..\infra\nic3-capturas
npm install
npx playwright install chromium
node capturar-evidencias.mjs ..\..
```

Incluye JUnit (K02–K06) y escenarios Gherkin (`CucumberNic3SuiteTest`).

Reporte BDD: `ms-catalogo/target/cucumber-nic3.html`

Script reporte + K01 (Docker):

```powershell
.\infra\scripts\nic3-generar-evidencias.ps1
```

Salida: `Nicolas/Evidencias/generado/`

## Gherkin

Feature: `ms-catalogo/src/test/resources/features/nic3_catalogo_prioridad.feature`

| Tag | Evidencia |
| --- | --- |
| @NIC3-K02 | PUT → Kafka key |
| @NIC3-K03 | JSON inválido Giannina |
| @NIC3-K04 | JSON válido → auditoría |
| @NIC3-K05 | Rabbit categoría EP2 |
| @NIC3-K06 | Key → misma partición |
| @NIC3-K01 @kafka-local | 3 particiones (solo con Docker Kafka) |
| @selenium @opcional | Captura UI (ver abajo) |

### K01 y Docker

```powershell
docker compose -f infra/kafka/compose.yaml up -d
.\infra\kafka\crear-topicos-ep3.ps1
mvn test -Dtest=CucumberNic3SuiteTest -Dcucumber.filter.tags="@NIC3-K01"
```

### Selenium (opcional, no corre en `mvn test` por defecto)

Requiere login manual en el navegador o sesión ya iniciada; útil para captura del panel catálogo.

```powershell
$env:NIC3_SELENIUM = "true"
$env:NIC3_UI_BASE_URL = "http://localhost:3000"
# $env:NIC3_SELENIUM_HEADLESS = "true"
mvn test -Dtest=CucumberNic3SuiteTest -Dcucumber.filter.tags="@selenium"
```

Capturas: `Evidencias/generado/screenshots/`

## Cloud (Ari ya desplegó A)

Para capturas en AWS (logs PUT, RDS): SSH a `184.196.102.98` y endpoints del inventario; los tests locales cubren la lógica exigida por la pauta.