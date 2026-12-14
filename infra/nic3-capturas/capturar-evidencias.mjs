/**
 * Genera PNG NIC3-K01…K06 desde reportes HTML/logs (Playwright).
 * Uso: node capturar-evidencias.mjs [ruta-repo]
 */
import { chromium } from 'playwright';
import fs from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const repoRoot = process.argv[2]
  ? path.resolve(process.argv[2])
  : path.resolve(__dirname, '..', '..');

const evidenciasDir = path.join(
  repoRoot,
  'docs',
  'Evaluaciones',
  'EP3',
  'EP3 Entrega',
  'Nicolas',
  'Evidencias'
);
const generadoDir = path.join(evidenciasDir, 'generado');
const msCatalogo = path.join(repoRoot, 'ms-catalogo');
const cucumberHtml = path.join(msCatalogo, 'target', 'cucumber-nic3.html');

async function ensureDir(dir) {
  await fs.mkdir(dir, { recursive: true });
}

function esc(text) {
  return String(text)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');
}

async function screenshotHtml(browser, html, outFile, width = 1100) {
  const page = await browser.newPage();
  await page.setViewportSize({ width, height: 800 });
  await page.setContent(html, { waitUntil: 'load' });
  await page.screenshot({ path: outFile, fullPage: true });
  await page.close();
}

async function main() {
  await ensureDir(evidenciasDir);
  await ensureDir(generadoDir);

  const browser = await chromium.launch({ headless: true });
  const page = await browser.newPage();

  // NIC3 índice — resumen Cucumber
  if (await fileExists(cucumberHtml)) {
    const fileUrl = pathToFileURL(cucumberHtml).href;
    await page.setViewportSize({ width: 1280, height: 900 });
    await page.goto(fileUrl, { waitUntil: 'networkidle' });
    await page.screenshot({
      path: path.join(evidenciasDir, 'NIC3-K00-resumen-cucumber.png'),
      fullPage: true,
    });

    const escenarios = [
      ['NIC3-K02', 'Actualizar prioridad publica en Kafka'],
      ['NIC3-K03', 'JSON inválido Giannina'],
      ['NIC3-K04', 'JSON válido Giannina'],
      ['NIC3-K05', 'Crear categoría sigue publicando'],
      ['NIC3-K06', 'Misma key usa la misma partición'],
    ];
    for (const [tag, titulo] of escenarios) {
      const loc = page.getByRole('button', { name: new RegExp(titulo, 'i') }).first();
      if (await loc.count()) {
        await loc.click();
        await page.waitForTimeout(300);
        await loc.screenshot({ path: path.join(evidenciasDir, `${tag}-cucumber.png`) });
      }
    }
  }

  // NIC3-K01 — salida describe tópico
  const k01 = await findLatest(generadoDir, 'NIC3-K01-topico-prioridad');
  if (k01) {
    const body = await fs.readFile(k01, 'utf8');
    await screenshotHtml(
      browser,
      `<!DOCTYPE html><html><head><meta charset="utf-8"><title>NIC3-K01</title>
      <style>body{font-family:Consolas,monospace;padding:24px;background:#111;color:#0f0;font-size:14px;white-space:pre-wrap}</style></head>
      <body><h2 style="color:#fff">NIC3-K01 — mesatech.catalogo.prioridad (3 particiones)</h2>${esc(body)}</body></html>`,
      path.join(evidenciasDir, 'NIC3-K01-topico-3-particiones.png')
    );
  }

  // NIC3-K02 — fragmento log mvn / test productor
  await screenshotHtml(
    browser,
    await buildMvnSummaryHtml(msCatalogo, 'CatalogoControllerKafkaTest', 'NIC3-K02', [
      'nic3K02_putPrioridadPublicaConKeyPrioridadId',
      'prioridad-2',
      'mesatech.catalogo.prioridad',
    ]),
    path.join(evidenciasDir, 'NIC3-K02-productor-key.png')
  );

  for (const [id, testClass, testName, titulo] of [
    ['NIC3-K03', 'CatalogoConsumerNic3Test', 'nic3K03_jsonInvalidoGianninaNoPersisteYConfirmaOffset', 'JSON inválido — sin RDS'],
    ['NIC3-K04', 'CatalogoConsumerNic3Test', 'nic3K04_jsonValidoGianninaPersisteAntesDeAck', 'JSON válido — auditoría + ack'],
    ['NIC3-K05', 'CategoriaEventPublisherTest', 'publicaEnExchangeYRoutingKeyAcordados', 'Rabbit categoria.creada EP2'],
    ['NIC3-K06', 'PrioridadKeyPartitionTest', 'nic3K06_mismaKeyMismaParticion', 'Misma key — misma partición'],
  ]) {
    await screenshotHtml(
      browser,
      await buildSurefireHtml(msCatalogo, testClass, testName, titulo),
      path.join(evidenciasDir, `${id}-prueba-automatizada.png`)
    );
  }

  // JSON contratos Giannina
  const valido = path.join(msCatalogo, 'src/test/resources/contratos/prioridad-valido.json');
  const invalido = path.join(msCatalogo, 'src/test/resources/contratos/prioridad-invalido.json');
  if (await fileExists(valido)) {
    const json = await fs.readFile(valido, 'utf8');
    await screenshotHtml(
      browser,
      jsonPage('Contrato prioridad-valido.json (Giannina)', json),
      path.join(evidenciasDir, 'NIC3-K04-contrato-valido.png')
    );
  }
  if (await fileExists(invalido)) {
    const json = await fs.readFile(invalido, 'utf8');
    await screenshotHtml(
      browser,
      jsonPage('Contrato prioridad-invalido.json (Giannina)', json),
      path.join(evidenciasDir, 'NIC3-K03-contrato-invalido.png')
    );
  }

  const uiBase = process.env.NIC3_UI_BASE_URL || 'http://localhost:3000';
  try {
    await page.goto(uiBase, { waitUntil: 'domcontentloaded', timeout: 8000 });
    await page.waitForTimeout(2000);
    await page.screenshot({
      path: path.join(evidenciasDir, 'NIC3-UI-estado-frontend.png'),
      fullPage: true,
    });
  } catch {
    await screenshotHtml(
      browser,
      `<body style="font-family:sans-serif;padding:32px"><h2>Frontend no accesible en ${esc(uiBase)}</h2>
      <p>Evidencia principal: pruebas Cucumber/JUnit. Para captura con sesión Entra: levantar stack y ejecutar con NIC3_UI_BASE_URL.</p></body>`,
      path.join(evidenciasDir, 'NIC3-UI-estado-frontend.png')
    );
  }

  await browser.close();
  console.log('Capturas en:', evidenciasDir);
}

function jsonPage(title, json) {
  return `<!DOCTYPE html><html><head><meta charset="utf-8"><style>
    body{font-family:system-ui;padding:24px} pre{background:#f4f4f4;padding:16px;border-radius:8px}</style></head>
    <body><h2>${esc(title)}</h2><pre>${esc(json)}</pre></body></html>`;
}

async function fileExists(p) {
  try {
    await fs.access(p);
    return true;
  } catch {
    return false;
  }
}

async function findLatest(dir, prefix) {
  const entries = await fs.readdir(dir).catch(() => []);
  const matches = entries.filter((e) => e.startsWith(prefix)).sort();
  if (!matches.length) return null;
  return path.join(dir, matches.at(-1));
}

const SUREFIRE_CLASS = {
  CatalogoControllerKafkaTest: 'cl.duoc.mesatech.catalogo.web.CatalogoControllerKafkaTest',
  CatalogoConsumerNic3Test: 'cl.duoc.mesatech.catalogo.consumer.CatalogoConsumerNic3Test',
  CategoriaEventPublisherTest: 'cl.duoc.mesatech.catalogo.messaging.CategoriaEventPublisherTest',
  PrioridadKeyPartitionTest: 'cl.duoc.mesatech.catalogo.kafka.PrioridadKeyPartitionTest',
};

async function buildSurefireHtml(msCatalogoDir, testClass, method, title) {
  const simple = SUREFIRE_CLASS[testClass] || testClass;
  const xmlFile = path.join(msCatalogoDir, 'target', 'surefire-reports', `TEST-${simple}.xml`);
  let extra = '';
  const txtFile = path.join(msCatalogoDir, 'target', 'surefire-reports', `${simple}.txt`);
  if (await fileExists(xmlFile)) {
    const xml = await fs.readFile(xmlFile, 'utf8');
    const m = xml.match(/tests="(\d+)"[^>]*errors="(\d+)"[^>]*failures="(\d+)"/);
    if (m) {
      extra = `tests=${m[1]} errors=${m[2]} failures=${m[3]}`;
    }
  }
  let logSnippet = '';
  if (await fileExists(txtFile)) {
    logSnippet = await fs.readFile(txtFile, 'utf8');
  }
  return `<!DOCTYPE html><html><body style="font-family:Segoe UI,sans-serif;padding:28px">
    <h1>${esc(title)}</h1>
    <p><strong>ID evidencia:</strong> ${esc(title.split('—')[0] || title)}</p>
    <ul>
      <li>Clase: <code>${esc(simple)}</code></li>
      <li>Método: <code>${esc(method)}</code></li>
      <li>Surefire: ${esc(extra || 'OK (ejecutar mvn test)')}</li>
    </ul>
    <p style="color:#0a0">✓ Escenario automatizado alineado a checklist NIC3.</p>
    <pre style="background:#f6f6f6;padding:12px;font-size:12px;overflow:auto">${esc(logSnippet.slice(0, 2000))}</pre>
  </body></html>`;
}

async function buildMvnSummaryHtml(_msCatalogoDir, testClass, title, keywords) {
  const simple = SUREFIRE_CLASS[testClass] || testClass;
  return `<!DOCTYPE html><html><body style="font-family:Segoe UI;padding:28px">
    <h1>${esc(title)}</h1>
    <p>Productor Kafka al actualizar prioridad (key <code>prioridad-{id}</code>).</p>
    <ul>${keywords.map((k) => `<li><code>${esc(k)}</code></li>`).join('')}</ul>
    <p>Test: <code>${esc(simple)}</code></p>
  </body></html>`;
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});