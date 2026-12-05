'use strict';

/**
 * Render de evidencia tipo Postman para cada caso de prueba.
 * El HTML se abre con Playwright y se captura como PNG.
 */

const CSS = `
  :root {
    --bg: #0b0f14;
    --panel: #121820;
    --panel-2: #0f141b;
    --border: #223041;
    --text: #d7e0ea;
    --muted: #8fa3b8;
    --green: #3fb950;
    --red: #f85149;
    --amber: #d29922;
    --blue: #58a6ff;
    --purple: #bc8cff;
  }
  * { box-sizing: border-box; }
  body {
    margin: 0; padding: 24px;
    background: radial-gradient(1200px 600px at 10% -10%, #16202c 0%, var(--bg) 55%);
    color: var(--text);
    font-family: "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
    font-size: 14px;
  }
  .card { max-width: 1180px; margin: 0 auto; }
  header.top { display: flex; align-items: flex-start; gap: 16px; margin-bottom: 18px; }
  .id {
    font-family: "Cascadia Code", Consolas, monospace;
    font-size: 26px; font-weight: 700; color: #fff;
    background: #1b2736; border: 1px solid var(--border);
    border-radius: 10px; padding: 6px 14px; white-space: nowrap;
  }
  .titles { flex: 1; }
  .titles h1 { margin: 2px 0 6px; font-size: 21px; font-weight: 700; color: #fff; }
  .titles .desc { color: var(--muted); font-size: 13.5px; line-height: 1.45; }
  .badges { display: flex; gap: 8px; flex-wrap: wrap; margin-top: 8px; }
  .badge {
    font-size: 11.5px; font-weight: 700; letter-spacing: .4px; text-transform: uppercase;
    padding: 4px 10px; border-radius: 999px; border: 1px solid var(--border); color: var(--muted);
    background: #0d131a;
  }
  .badge.pass { color: #04110a; background: var(--green); border-color: var(--green); }
  .badge.fail { color: #1a0505; background: var(--red); border-color: var(--red); }
  .badge.cat { color: var(--purple); border-color: #3d2a5c; background: #1c1426; }

  .grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
  @media (max-width: 900px) { .grid { grid-template-columns: 1fr; } }
  .panel {
    background: var(--panel); border: 1px solid var(--border); border-radius: 12px;
    overflow: hidden;
  }
  .panel h2 {
    margin: 0; padding: 10px 14px; font-size: 12px; letter-spacing: .8px;
    text-transform: uppercase; color: var(--muted); border-bottom: 1px solid var(--border);
    background: var(--panel-2);
  }
  .panel .body { padding: 14px; }
  .reqline {
    display: flex; align-items: center; gap: 10px; margin-bottom: 12px;
    font-family: "Cascadia Code", Consolas, monospace; font-size: 13.5px;
    word-break: break-all;
  }
  .verb {
    font-weight: 800; font-size: 12px; padding: 4px 9px; border-radius: 6px;
    background: #123152; color: #7cc4ff; border: 1px solid #1d4d7a;
  }
  .verb.POST { background: #12301c; color: #6fdb8b; border-color: #1f5a31; }
  .verb.PUT { background: #33280e; color: #e3b341; border-color: #64501a; }
  .verb.DELETE { background: #331314; color: #ff8b84; border-color: #66201f; }
  .verb.OPTIONS { background: #241b33; color: #c9a2ff; border-color: #4c3672; }
  .url { color: #cfe3ff; }

  table.kv { width: 100%; border-collapse: collapse; font-size: 12.5px; }
  table.kv td { padding: 5px 8px; border-bottom: 1px solid #1b2531; vertical-align: top; }
  table.kv td.k { color: var(--muted); width: 34%; font-family: "Cascadia Code", Consolas, monospace; }
  table.kv td.v { color: #cfe3ff; font-family: "Cascadia Code", Consolas, monospace; word-break: break-all; }

  pre.code {
    margin: 0; padding: 12px; background: #080c11; border: 1px solid #1b2531; border-radius: 8px;
    color: #c9d7e6; font-family: "Cascadia Code", Consolas, monospace; font-size: 12.5px;
    line-height: 1.55; white-space: pre-wrap; word-break: break-word; max-height: 420px; overflow: auto;
  }
  .empty { color: var(--muted); font-style: italic; }

  .meta { display: flex; gap: 14px; flex-wrap: wrap; margin-bottom: 12px; }
  .status {
    font-weight: 800; font-family: "Cascadia Code", Consolas, monospace;
    padding: 5px 12px; border-radius: 8px; font-size: 14px;
  }
  .status.ok { background: #10291a; color: #5ce07f; border: 1px solid #1f5a31; }
  .status.warn { background: #2f270d; color: #e3b341; border: 1px solid #64501a; }
  .status.err { background: #331314; color: #ff8b84; border: 1px solid #66201f; }
  .meta .item { color: var(--muted); font-size: 12.5px; }
  .meta .item b { color: var(--text); font-family: "Cascadia Code", Consolas, monospace; }

  .asserts { margin-top: 16px; }
  .asserts h2 { margin: 0 0 10px; font-size: 13px; color: var(--muted); text-transform: uppercase; letter-spacing: .8px; }
  .assert {
    display: flex; gap: 10px; align-items: flex-start; padding: 8px 12px; border-radius: 8px;
    border: 1px solid #1b2531; background: #0d1319; margin-bottom: 6px; font-size: 12.8px;
  }
  .assert .mark { font-weight: 800; width: 42px; font-size: 11px; letter-spacing: .4px; padding-top: 1px; }
  .assert.ok .mark { color: var(--green); }
  .assert.ko .mark { color: var(--red); }
  .assert .label { flex: 1; }
  .assert .exp { color: var(--muted); font-family: "Cascadia Code", Consolas, monospace; font-size: 11.8px; }

  .timings { display: flex; gap: 6px; flex-wrap: wrap; margin-top: 8px; }
  .chip {
    font-family: "Cascadia Code", Consolas, monospace; font-size: 11.5px;
    padding: 3px 8px; border-radius: 6px; background: #0d1a12; color: #8fd8a4; border: 1px solid #1f4a2c;
  }
  footer { margin-top: 16px; color: #5f7286; font-size: 11.5px; text-align: center; }
`;

function escapeHtml(value) {
  return String(value)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function statusClass(status) {
  if (status >= 500) return 'err';
  if (status >= 400) return 'warn';
  return 'ok';
}

function formatJson(text) {
  if (!text) return '';
  try {
    return JSON.stringify(JSON.parse(text), null, 2);
  } catch {
    return text;
  }
}

function renderHeaders(headers) {
  const entries = Object.entries(headers || {});
  if (entries.length === 0) return '<p class="empty">Sin cabeceras</p>';
  return `<table class="kv">${entries
    .map(([k, v]) => `<tr><td class="k">${escapeHtml(k)}</td><td class="v">${escapeHtml(v)}</td></tr>`)
    .join('')}</table>`;
}

function renderCaseHtml(view) {
  const { caseDef, request, response, assertions, pass, runs, generatedAt } = view;
  const body = request.bodyText;
  const assertionsHtml = assertions
    .map(
      (a) => `<div class="assert ${a.passed ? 'ok' : 'ko'}">
        <span class="mark">${a.passed ? 'PASS' : 'FAIL'}</span>
        <span class="label">${escapeHtml(a.label)}
          <div class="exp">esperado: ${escapeHtml(a.expected)}${a.actual !== undefined ? ` | obtenido: ${escapeHtml(a.actual)}` : ''}</div>
        </span>
      </div>`
    )
    .join('');

  const timingsHtml = runs && runs.length > 1
    ? `<div class="timings">${runs
        .map((r) => `<span class="chip">${r.status} · ${r.ms} ms</span>`)
        .join('')}</div>`
    : '';

  return `<!doctype html>
<html lang="es"><head><meta charset="utf-8"><title>${escapeHtml(caseDef.id)} · ${escapeHtml(caseDef.title)}</title>
<style>${CSS}</style></head>
<body>
  <div class="card">
    <header class="top">
      <div class="id">${escapeHtml(caseDef.id)}</div>
      <div class="titles">
        <h1>${escapeHtml(caseDef.title)}</h1>
        <div class="desc">${escapeHtml(caseDef.description)}</div>
        <div class="badges">
          <span class="badge cat">${escapeHtml(caseDef.category)}</span>
          <span class="badge ${pass ? 'pass' : 'fail'}">${pass ? 'PASS' : 'FAIL'}</span>
          <span class="badge">esperado ${caseDef.expectedStatus}</span>
        </div>
      </div>
    </header>

    <div class="grid">
      <section class="panel">
        <h2>Request</h2>
        <div class="body">
          <div class="reqline">
            <span class="verb ${escapeHtml(request.method)}">${escapeHtml(request.method)}</span>
            <span class="url">${escapeHtml(request.url)}</span>
          </div>
          <h2 style="all:unset;display:block;color:var(--muted);font-size:11.5px;margin:2px 0 6px;">Headers</h2>
          ${renderHeaders(request.headers)}
          <h2 style="all:unset;display:block;color:var(--muted);font-size:11.5px;margin:14px 0 6px;">Body</h2>
          ${body ? `<pre class="code">${escapeHtml(formatJson(body))}</pre>` : '<p class="empty">Sin cuerpo</p>'}
        </div>
      </section>

      <section class="panel">
        <h2>Response</h2>
        <div class="body">
          <div class="meta">
            <span class="status ${statusClass(response.status)}">${response.status} ${escapeHtml(response.statusText || '')}</span>
            <span class="item">tiempo <b>${response.ms} ms</b></span>
            <span class="item">tamaño <b>${response.size} B</b></span>
          </div>
          <h2 style="all:unset;display:block;color:var(--muted);font-size:11.5px;margin:2px 0 6px;">Headers</h2>
          ${renderHeaders(response.headers)}
          <h2 style="all:unset;display:block;color:var(--muted);font-size:11.5px;margin:14px 0 6px;">Body</h2>
          ${response.bodyText ? `<pre class="code">${escapeHtml(formatJson(response.bodyText))}</pre>` : '<p class="empty">Sin cuerpo (respuesta vacía)</p>'}
          ${timingsHtml}
        </div>
      </section>
    </div>

    <section class="asserts">
      <h2>Validaciones del caso</h2>
      ${assertionsHtml || '<p class="empty">Sin validaciones automáticas</p>'}
    </section>

    <footer>Panoltli API · evidencia generada el ${escapeHtml(generatedAt)} · perfil QA local</footer>
  </div>
</body></html>`;
}

const GALLERY_CSS = `
  :root { --bg:#0b0e14; --panel:#121820; --border:#223041; --text:#d7e0ea; --muted:#8fa3b8; --green:#3fb950; --red:#f85149; }
  * { box-sizing: border-box; }
  body { margin:0; padding:32px; background: radial-gradient(1200px 500px at 50% -10%, #17222f 0%, var(--bg) 60%); color:var(--text); font-family:"Segoe UI",Roboto,Arial,sans-serif; }
  .wrap { max-width:1500px; margin:0 auto; }
  h1 { margin:0 0 6px; font-size:28px; color:#fff; }
  .sub { color:var(--muted); font-size:14px; margin-bottom:18px; }
  .summary { display:flex; gap:10px; flex-wrap:wrap; margin:18px 0 26px; }
  .pill { padding:7px 14px; border-radius:999px; border:1px solid var(--border); background:var(--panel); font-size:13px; color:var(--muted); }
  .pill b { color:#fff; }
  .pill.ok { border-color:#1f5a31; } .pill.ok b { color:var(--green); }
  .pill.ko { border-color:#66201f; } .pill.ko b { color:var(--red); }
  .grid { display:grid; grid-template-columns:repeat(auto-fit,minmax(420px,1fr)); gap:18px; }
  .c { background:var(--panel); border:1px solid var(--border); border-radius:12px; overflow:hidden; transition:border-color .15s, transform .15s; }
  .c:hover { border-color:#3a5878; transform:translateY(-2px); }
  .c .cap { padding:10px 14px; display:flex; align-items:center; gap:10px; border-bottom:1px solid var(--border); }
  .c .cap .id { font-family:"Cascadia Code",Consolas,monospace; font-weight:700; color:#fff; }
  .c .cap .t { flex:1; color:var(--muted); font-size:12.5px; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
  .tag { font-size:10.5px; font-weight:700; padding:3px 8px; border-radius:999px; letter-spacing:.4px; }
  .tag.pass { background:#10291a; color:#5ce07f; border:1px solid #1f5a31; }
  .tag.fail { background:#331314; color:#ff8b84; border:1px solid #66201f; }
  .tag.cat { background:#1c1426; color:#c9a2ff; border:1px solid #3d2a5c; }
  .c img { display:block; width:100%; cursor:zoom-in; background:#080c11; }
  h2.sec { margin:34px 0 14px; font-size:17px; color:#e6eef7; }
  .note { color:var(--muted); font-size:13px; margin:-4px 0 14px; }
  footer { margin-top:36px; color:#5f7286; font-size:12px; text-align:center; }
`;

function renderGallery({ results, title, baseUrl, generatedAt, before }) {
  const passed = results.filter((r) => r.pass).length;
  const failed = results.length - passed;
  const cards = results
    .map(
      (r) => `<div class="c">
        <div class="cap">
          <span class="id">${escapeHtml(r.id)}</span>
          <span class="t">${escapeHtml(r.title)}</span>
          <span class="tag cat">${escapeHtml(r.category)}</span>
          <span class="tag ${r.pass ? 'pass' : 'fail'}">${r.pass ? 'PASS' : 'FAIL'}</span>
        </div>
        <img src="${escapeHtml(r.image)}" alt="${escapeHtml(r.id)}" loading="lazy" onclick="window.open(this.src,'_blank')">
      </div>`
    )
    .join('');

  const beforeSection = before && before.length
    ? `<h2 class="sec">Estado previo a las correcciones</h2>
       <p class="note">Capturas tomadas antes de aplicar los arreglos. Muestran el defecto real reportado en la matriz.</p>
       <div class="grid">${before
         .map(
           (r) => `<div class="c">
             <div class="cap">
               <span class="id">${escapeHtml(r.id)}</span>
               <span class="t">${escapeHtml(r.title)}</span>
               <span class="tag cat">antes</span>
               <span class="tag fail">${r.actualStatus !== r.expectedStatus ? `${escapeHtml(String(r.actualStatus))} ≠ ${escapeHtml(String(r.expectedStatus))}` : 'fallo de validación'}</span>
             </div>
             <img src="antes/${escapeHtml(r.id)}.png" alt="${escapeHtml(r.id)} antes" loading="lazy" onclick="window.open(this.src,'_blank')">
           </div>`
         )
         .join('')}</div>`
    : '';

  return `<!doctype html>
<html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>${escapeHtml(title)}</title><style>${GALLERY_CSS}</style></head>
<body><div class="wrap">
  <h1>${escapeHtml(title)}</h1>
  <div class="sub">Servicio bajo prueba: <b>${escapeHtml(baseUrl)}</b> · perfil QA local · ${escapeHtml(generatedAt)}</div>
  <div class="summary">
    <span class="pill">Casos <b>${results.length}</b></span>
    <span class="pill ok">PASS <b>${passed}</b></span>
    <span class="pill ko">FAIL <b>${failed}</b></span>
  </div>
  <div class="grid">${cards}</div>
  ${beforeSection}
  <footer>Haz clic en cualquier captura para abrirla en tamaño completo.</footer>
</div></body></html>`;
}

module.exports = { renderCaseHtml, renderGallery };
