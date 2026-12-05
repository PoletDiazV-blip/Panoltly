#!/usr/bin/env node
'use strict';

/**
 * Ejecuta la matriz de casos QA contra la API local, mide la respuesta real
 * y genera una captura PNG tipo Postman por caso.
 *
 * Uso:
 *   node docs/testing/scripts/tomar-capturas.js
 *   node docs/testing/scripts/tomar-capturas.js --out docs/testing/evidencias/antes --only CP-14,CP-17 --allow-failures --no-gallery
 *
 * Requisitos:
 *   npm install
 *   npx playwright install chromium
 *   API corriendo con el perfil qa en http://localhost:8080
 */

const fs = require('fs');
const path = require('path');
const jwt = require('jsonwebtoken');
const { chromium } = require('playwright');
const { renderCaseHtml, renderGallery } = require('./render');

const QA_DIR = path.resolve(__dirname, '..');

function argValue(name, fallback) {
  const index = process.argv.indexOf(name);
  if (index === -1) return fallback;
  const value = process.argv[index + 1];
  return value && !value.startsWith('--') ? value : fallback;
}

const baseUrl = argValue('--base', process.env.QA_BASE_URL || 'http://localhost:8080').replace(/\/+$/, '');
const outDir = path.resolve(argValue('--out', path.join(QA_DIR, 'evidencias')));
const allowFailures = process.argv.includes('--allow-failures');
const noGallery = process.argv.includes('--no-gallery');
const only = argValue('--only', '')
  .split(',')
  .map((id) => id.trim().toUpperCase())
  .filter(Boolean);

const config = JSON.parse(fs.readFileSync(path.join(QA_DIR, 'casos.json'), 'utf8'));
const generatedAt = new Date().toISOString();

function fail(message) {
  console.error(`\n[ERROR] ${message}\n`);
  process.exit(1);
}

/* ----------------------------- utilidades HTTP ----------------------------- */

async function api(method, targetPath, options = {}) {
  const url = baseUrl + targetPath;
  const headers = { ...(options.headers || {}) };
  let payload;

  if (options.rawBody !== undefined) {
    payload = options.rawBody;
    headers['Content-Type'] = 'application/json';
  } else if (options.body !== undefined) {
    payload = JSON.stringify(options.body);
    headers['Content-Type'] = 'application/json';
  }

  if (options.token) {
    headers['Authorization'] = `Bearer ${options.token}`;
  }

  const started = performance.now();
  const response = await fetch(url, {
    method,
    headers,
    body: payload,
    redirect: 'manual'
  });
  const ms = Math.round(performance.now() - started);
  const text = await response.text();

  return {
    url,
    status: response.status,
    statusText: response.statusText,
    ms,
    size: Buffer.byteLength(text),
    headers: Object.fromEntries(response.headers.entries()),
    text,
    sentHeaders: headers,
    sentBody: payload
  };
}

function median(values) {
  const sorted = [...values].sort((a, b) => a - b);
  const middle = Math.floor(sorted.length / 2);
  return sorted.length % 2 ? sorted[middle] : Math.round((sorted[middle - 1] + sorted[middle]) / 2);
}

/* --------------------------- resolución de JSONPath ------------------------- */

function resolvePath(root, expression) {
  if (!expression || expression === '$') return root;
  const tokens = [];
  const rest = expression.replace(/^\$/, '');
  const regex = /\.([A-Za-z0-9_]+)|\[(\d+)\]/g;
  let match;
  while ((match = regex.exec(rest)) !== null) {
    tokens.push(match[1] !== undefined ? match[1] : Number(match[2]));
  }
  let current = root;
  for (const token of tokens) {
    if (current === null || current === undefined) return undefined;
    current = current[token];
  }
  return current;
}

function materialize(value, vars) {
  if (typeof value === 'string') {
    let result = value.replace(/\{\{([A-Za-z0-9_]+)\}\}/g, (original, key) =>
      Object.prototype.hasOwnProperty.call(vars, key) ? String(vars[key]) : original
    );
    if (result === '__LONG_1001__') result = 'x'.repeat(1001);
    return result;
  }
  if (Array.isArray(value)) return value.map((item) => materialize(item, vars));
  if (value && typeof value === 'object') {
    const result = {};
    for (const [key, item] of Object.entries(value)) result[key] = materialize(item, vars);
    return result;
  }
  return value;
}

/* ------------------------------- assertions -------------------------------- */

function evaluateAssertions(caseDef, response, runs) {
  const assertions = [];
  const parsedBody = (() => {
    try {
      return JSON.parse(response.text);
    } catch {
      return undefined;
    }
  })();

  assertions.push({
    label: `Status HTTP ${caseDef.expectedStatus}`,
    passed: response.status === caseDef.expectedStatus,
    expected: String(caseDef.expectedStatus),
    actual: String(response.status)
  });

  for (const assertion of caseDef.assertions || []) {
    if (assertion.type === 'header') {
      const value = response.headers[assertion.name.toLowerCase()];
      let passed;
      if (assertion.exists) passed = value !== undefined;
      else if (assertion.contains) passed = typeof value === 'string' && value.includes(assertion.contains);
      else if (assertion.equals) passed = value === assertion.equals;
      assertions.push({
        label: `Header ${assertion.name}${assertion.contains ? ` contiene "${assertion.contains}"` : assertion.exists ? ' presente' : ''}`,
        passed,
        expected: assertion.contains || assertion.equals || 'presente',
        actual: value === undefined ? '(ausente)' : value
      });
      continue;
    }

    if (assertion.type === 'json') {
      const value = resolvePath(parsedBody, assertion.path);
      let passed;
      let expected;
      if (assertion.exists) {
        passed = value !== undefined && value !== null;
        expected = 'existe';
      } else if (assertion.equals !== undefined) {
        passed = value === assertion.equals;
        expected = JSON.stringify(assertion.equals);
      } else if (assertion.isArray) {
        passed = Array.isArray(value);
        expected = 'arreglo';
      } else if (assertion.minLength !== undefined) {
        passed = Array.isArray(value) ? value.length >= assertion.minLength : typeof value === 'string' && value.length >= assertion.minLength;
        expected = `longitud >= ${assertion.minLength}`;
      } else if (assertion.maxLength !== undefined) {
        passed = Array.isArray(value) ? value.length <= assertion.maxLength : typeof value === 'string' && value.length <= assertion.maxLength;
        expected = `longitud <= ${assertion.maxLength}`;
      } else if (assertion.min !== undefined) {
        passed = typeof value === 'number' && value >= assertion.min;
        expected = `>= ${assertion.min}`;
      }
      assertions.push({
        label: `JSON ${assertion.path}`,
        passed,
        expected,
        actual: value === undefined ? '(no encontrado)' : JSON.stringify(value)
      });
      continue;
    }

    if (assertion.type === 'bodyEmpty') {
      assertions.push({
        label: 'Cuerpo de respuesta vacío',
        passed: response.text.trim() === '',
        expected: 'vacío',
        actual: response.text.trim() === '' ? 'vacío' : `${response.size} B`
      });
      continue;
    }

    if (assertion.type === 'bodyContains') {
      const missing = (assertion.values || []).filter((value) => !response.text.includes(value));
      assertions.push({
        label: `Cuerpo contiene ${assertion.values.map((v) => `"${v}"`).join(', ')}`,
        passed: missing.length === 0,
        expected: 'todas las cadenas',
        actual: missing.length ? `faltan: ${missing.join(', ')}` : 'todas presentes'
      });
      continue;
    }

    if (assertion.type === 'bodyNotContains') {
      const leaked = (assertion.values || []).filter(
        (value) => response.text.toLowerCase().includes(value.toLowerCase())
      );
      assertions.push({
        label: 'Sin fuga de detalles internos',
        passed: leaked.length === 0,
        expected: 'ninguna cadena técnica',
        actual: leaked.length ? `encontradas: ${leaked.join(', ')}` : 'sin coincidencias'
      });
      continue;
    }

    if (assertion.type === 'time') {
      const value = runs.length > 1 ? median(runs.map((run) => run.ms)) : response.ms;
      assertions.push({
        label: `Tiempo de respuesta <= ${assertion.maxMs} ms`,
        passed: value <= assertion.maxMs,
        expected: `<= ${assertion.maxMs} ms`,
        actual: `${value} ms`
      });
      continue;
    }
  }

  return assertions;
}

/* ------------------------------ redacción ---------------------------------- */

function maskToken(token) {
  const parts = String(token).split('.');
  return `${parts[0] || 'eyJ'}...REDACTED`;
}

function redactJson(value) {
  if (Array.isArray(value)) return value.map(redactJson);
  if (value && typeof value === 'object') {
    const result = {};
    for (const [key, item] of Object.entries(value)) {
      const lower = key.toLowerCase();
      if (lower.includes('password') || lower.includes('secret')) result[key] = '***';
      else if (lower.includes('token')) result[key] = typeof item === 'string' ? maskToken(item) : '***';
      else result[key] = redactJson(item);
    }
    return result;
  }
  return value;
}

function redactBodyText(text) {
  if (!text) return text;
  try {
    const parsed = JSON.parse(text);
    let redacted = redactJson(parsed);
    if (typeof redacted === 'object' && redacted !== null && !Array.isArray(redacted) && Array.isArray(parsed)) {
      redacted = parsed.map(redactJson);
    }
    return JSON.stringify(redacted, null, 2);
  } catch {
    return text;
  }
}

function redactHeaders(headers) {
  const copy = { ...headers };
  if (copy.Authorization && copy.Authorization.startsWith('Bearer ')) {
    copy.Authorization = `Bearer ${maskToken(copy.Authorization.slice(7))}`;
  }
  return copy;
}

/* -------------------------------- tokens QA -------------------------------- */

async function login(email, password) {
  const response = await api('POST', '/api/v1/auth/login', { body: { email, password } });
  if (response.status !== 200) {
    fail(`No fue posible iniciar sesión como ${email}. HTTP ${response.status}: ${response.text}`);
  }
  return JSON.parse(response.text).token;
}

function buildDerivedTokens(primaryToken) {
  const secret = config.qa.jwtSecret;
  const now = Math.floor(Date.now() / 1000);

  const signed = (subject, exp) =>
    jwt.sign({ sub: subject, iat: now, exp }, secret, { algorithm: 'HS384' });

  const parts = primaryToken.split('.');
  const tamperedSignature =
    (parts[2][0] === 'a' ? 'b' : 'a') + parts[2].slice(1);

  return {
    expired: signed(config.qa.primaryEmail, now - 3600),
    ghost: signed(config.qa.ghostEmail, now + 3600),
    disabled: signed(config.qa.pendingEmail, now + 3600),
    tampered: `${parts[0]}.${parts[1]}.${tamperedSignature}`
  };
}

/* --------------------------------- runner ---------------------------------- */

async function main() {
  console.log(`Panoltli QA · ${baseUrl}`);
  console.log(`Salida: ${outDir}\n`);

  let health;
  try {
    health = await api('GET', '/');
  } catch (error) {
    fail(
      `No hay respuesta en ${baseUrl}. Inicia la API con:\n` +
        `  .\\gradlew.bat bootRun --args="--spring.profiles.active=qa"\n` +
        `Detalle: ${error.message}`
    );
  }
  if (health.status !== 200) {
    fail(`La API respondió ${health.status} en /. Revisa que el perfil qa esté activo.`);
  }

  const tokens = {
    primary: await login(config.qa.primaryEmail, config.qa.password),
    secondary: await login(config.qa.secondaryEmail, config.qa.password)
  };
  Object.assign(tokens, buildDerivedTokens(tokens.primary));

  const vars = {};
  const cases = config.cases.filter((item) => only.length === 0 || only.includes(item.id));

  fs.mkdirSync(outDir, { recursive: true });

  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1280, height: 900 }, deviceScaleFactor: 1 });
  const results = [];

  try {
    for (const caseDef of cases) {
      if (caseDef.flow === 'idor') {
        const seed = await api('POST', '/api/v1/history', {
          token: tokens.primary,
          body: { inputText: 'Entrada de usuario A', translatedOutput: 'Entrada de usuario A' }
        });
        if (seed.status !== 201) {
          fail(`No se pudo preparar el caso IDOR (${caseDef.id}). HTTP ${seed.status}: ${seed.text}`);
        }
        vars.idorHistoryId = resolvePath(JSON.parse(seed.text), '$.id');
      }

      const requestPath = materialize(caseDef.path, vars);
      const requestBody = caseDef.body !== undefined ? materialize(caseDef.body, vars) : undefined;
      const rawBody = caseDef.rawBody !== undefined ? materialize(caseDef.rawBody, vars) : undefined;
      const token =
        caseDef.auth && caseDef.auth !== 'none' ? tokens[caseDef.auth] : undefined;

      const repeat = caseDef.repeat || 1;
      const runs = [];
      let response;

      for (let index = 0; index < repeat; index += 1) {
        response = await api(caseDef.method, requestPath, {
          token,
          body: requestBody,
          rawBody,
          headers: caseDef.headers
        });
        runs.push({ status: response.status, ms: response.ms });
      }

      if (caseDef.capture && response.text) {
        try {
          const parsed = JSON.parse(response.text);
          for (const [name, expression] of Object.entries(caseDef.capture)) {
            const value = resolvePath(parsed, expression);
            if (value !== undefined) vars[name] = value;
          }
        } catch {
          /* la captura no aplica si el cuerpo no es JSON */
        }
      }

      const assertions = evaluateAssertions(caseDef, response, runs);
      const pass = assertions.every((assertion) => assertion.passed);

      const image = `${caseDef.id}.png`;
      const html = renderCaseHtml({
        caseDef,
        request: {
          method: caseDef.method,
          url: response.url,
          headers: redactHeaders(response.sentHeaders),
          bodyText: redactBodyText(response.sentBody)
        },
        response: {
          status: response.status,
          statusText: response.statusText,
          ms: response.ms,
          size: response.size,
          headers: response.headers,
          bodyText: redactBodyText(response.text)
        },
        assertions,
        pass,
        runs,
        generatedAt
      });

      await page.setContent(html, { waitUntil: 'load' });
      await page.screenshot({ path: path.join(outDir, image), fullPage: true });

      results.push({
        id: caseDef.id,
        category: caseDef.category,
        title: caseDef.title,
        expectedStatus: caseDef.expectedStatus,
        actualStatus: response.status,
        ms: response.ms,
        runs,
        pass,
        assertions,
        image
      });

      const mark = pass ? 'PASS' : 'FAIL';
      console.log(`${caseDef.id}  ${mark}  HTTP ${response.status} (esperado ${caseDef.expectedStatus})  ${response.ms} ms`);

      if (caseDef.cleanup) {
        try {
          const cleanupPath = materialize(caseDef.cleanup.path, vars);
          await api(caseDef.cleanup.method, cleanupPath, { token: tokens[caseDef.cleanup.auth] });
        } catch (error) {
          console.warn(`  aviso: no se pudo limpiar ${caseDef.id}: ${error.message}`);
        }
      }
    }
  } finally {
    await browser.close();
  }

  const passed = results.filter((item) => item.pass).length;
  const summary = { total: results.length, passed, failed: results.length - passed };

  const report = {
    generatedAt,
    baseUrl,
    profile: 'qa',
    summary,
    cases: results
  };
  fs.writeFileSync(path.join(outDir, 'resultados.json'), `${JSON.stringify(report, null, 2)}\n`);

  if (!noGallery) {
    let before;
    const beforeReportPath = path.join(outDir, 'antes', 'resultados.json');
    if (fs.existsSync(beforeReportPath)) {
      before = JSON.parse(fs.readFileSync(beforeReportPath, 'utf8')).cases.map((item) => ({
        id: item.id,
        title: item.title,
        expectedStatus: item.expectedStatus,
        actualStatus: item.actualStatus
      }));
    }
    const gallery = renderGallery({
      results,
      before,
      title: 'Panoltli API · Evidencias de pruebas QA',
      baseUrl,
      generatedAt
    });
    fs.writeFileSync(path.join(outDir, 'index.html'), gallery);
    console.log(`\nGalería: ${path.join(outDir, 'index.html')}`);
  }

  console.log(`\nResumen: ${summary.passed}/${summary.total} PASS, ${summary.failed} FAIL`);

  if (summary.failed > 0 && !allowFailures) {
    process.exitCode = 1;
  }
}

main().catch((error) => {
  console.error(error);
  process.exit(1);
});
