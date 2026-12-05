# Pruebas QA de la API Panoltli (U4)

Esta carpeta contiene la entrega de aseguramiento de calidad del backend: la matriz de casos, la automatización que produce evidencia tipo Postman, las capturas y la galería navegable.

- **Resultado de la última ejecución:** **27/27 casos PASS** (0 fallos) contra `http://localhost:8080` con el perfil `qa`.
- **Galería de evidencias:** [`evidencias/index.html`](evidencias/index.html)
- **Reporte crudo:** [`evidencias/resultados.json`](evidencias/resultados.json)
- **Resumen estructurado (casos, categorías y defectos):** [`resultados.json`](resultados.json)
- **Matriz detallada (incluye hallazgos y correcciones):** [`matriz-pruebas.md`](matriz-pruebas.md)
- **Fuente de verdad de los casos:** [`casos.json`](casos.json)

## Contenido

| Ruta | Descripción |
|---|---|
| `casos.json` | 27 casos con método, ruta, autenticación, cuerpo, estado esperado y aserciones. |
| `matriz-pruebas.md` | Matriz ejecutada, hallazgos reales H1–H8, trazabilidad y limitaciones. |
| `scripts/tomar-capturas.js` | Runner con `fetch()`, motor de aserciones, generación de JWT, redacción y capturas con Playwright. |
| `scripts/render.js` | Plantilla HTML tipo Postman y galería oscura responsive. |
| `scripts/run-qa.ps1` | Arranque del perfil QA y ejecución de la matriz en un solo paso. |
| `evidencias/CP-01.png` … `CP-27.png` | Capturas del estado corregido (solicitud, estado HTTP y cuerpo JSON). |
| `evidencias/antes/` | Capturas del estado previo de los 8 defectos reproducidos. |
| `evidencias/index.html` | Galería con ambas secciones (después y antes). |

## Cómo reproducir

Desde la raíz del repositorio, en PowerShell:

```powershell
# 1. Dependencias de automatización
npm install
npx playwright install chromium

# 2. API local con perfil QA (H2 en memoria + datos sembrados)
.\gradlew.bat bootRun --args="--spring.profiles.active=qa"

# 3. En otra terminal: correr los 27 casos, generar capturas y galería
node docs/testing/scripts/tomar-capturas.js
```

El runner imprime el resultado por caso y escribe `evidencias/resultados.json` y `evidencias/index.html`.

Opciones útiles:

```powershell
# Solo un subconjunto de casos, sin regenerar la galería
node docs/testing/scripts/tomar-capturas.js --only CP-01,CP-17 --no-gallery

# Guardar en otra carpeta y tolerar fallos (usado para el estado previo)
node docs/testing/scripts/tomar-capturas.js --out docs/testing/evidencias/antes --allow-failures --no-gallery
```

## Perfil `qa`

El perfil `qa` levanta H2 en memoria y siembra datos deterministas; no toca producción ni requiere Supabase/Railway.

| Cuenta | Correo | Estado |
|---|---|---|
| Principal | `qa.user@panoltli.test` | habilitada |
| Secundaria | `qa.second@panoltli.test` | habilitada (prueba IDOR) |
| Pendiente | `qa.pending@panoltli.test` | deshabilitada (CP-27) |

La contraseña es un fixture del perfil de pruebas (`QaPanoltli2026!`), no una credencial real. El correo saliente apunta a `localhost:1025`. En las capturas, los tokens y contraseñas se muestran redactados.

## Categorías cubiertas

- **Funcional:** CP-01 a CP-07 (200/201/204).
- **Validación:** CP-08 a CP-12 (400, JSON malformado, rangos, campos obligatorios).
- **Lógica de negocio:** CP-13 a CP-16 (duplicados, 404, propiedad).
- **Seguridad:** CP-17 a CP-21 y CP-25 a CP-27 (401 sin token/alterado/expirado, inyección SQL, XSS, IDOR, token fantasma, cuenta deshabilitada).
- **Buenas prácticas REST:** CP-22 a CP-24 (CORS, 405, `Content-Type` y latencia).

## Publicación

La galería usa rutas relativas, por lo que puede publicarse con raw.githack una vez subida a `main`:

```
https://raw.githack.com/<usuario>/<repo>/main/docs/testing/evidencias/index.html
```

## Notas de seguridad

- No se incluyen contraseñas de producción, cadenas de conexión ni secretos reales.
- El secreto JWT del perfil `qa` es exclusivo para pruebas locales.
- Los fixtures y el perfil `qa` no se activan por defecto en producción.
