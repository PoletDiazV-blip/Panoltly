# Matriz de pruebas QA — Panoltli API (U4)

- **Proyecto:** Panoltli Back — API REST de traducción de Lengua de Señas Mexicana.
- **Entorno de ejecución:** local, perfil `qa` (H2 en memoria), `http://localhost:8080`.
- **Fecha de ejecución:** 2026-12-05.
- **Resultado global:** **27/27 casos PASS**, 0 fallos.
- **Evidencia:** capturas PNG tipo Postman en [`evidencias/`](evidencias/) y galería [`evidencias/index.html`](evidencias/index.html).
- **Reporte crudo:** [`evidencias/resultados.json`](evidencias/resultados.json).
- **Smoke complementario (Newman):** 7 peticiones, 13 aserciones, 0 fallos (`evidencias/newman-report.json`).

## 1. Alcance

La matriz cubre las cinco categorías solicitadas:

| Categoría | Casos | Total |
|---|---|---|
| Funcional (camino feliz 200/201/204) | CP-01 a CP-07 | 7 |
| Validación de tipos y esquema (400) | CP-08 a CP-12 | 5 |
| Lógica de negocio (404, duplicados, propiedad) | CP-13 a CP-16 | 4 |
| Seguridad (401/403, inyección, XSS, IDOR) | CP-17 a CP-21, CP-25 a CP-27 | 8 |
| Buenas prácticas REST (CORS, verbos, latencia) | CP-22 a CP-24 | 3 |

Cada caso está definido en [`casos.json`](casos.json), que es la fuente de verdad de la automatización: método, ruta, autenticación, cuerpo, estado esperado y aserciones.

## 2. Matriz ejecutada

| ID | Categoría | Petición | Escenario | Esperado | Obtenido | Estado | Evidencia |
|---|---|---|---|---|---|---|---|
| CP-01 | Funcional | `GET /` | Bienvenida y health check | 200, `app=Panoltli API`, `status=ONLINE` | 200 | PASS | [CP-01](evidencias/CP-01.png) |
| CP-02 | Funcional | `POST /api/v1/auth/login` | Credenciales válidas de la cuenta QA | 200, JWT y datos del usuario | 200 | PASS | [CP-02](evidencias/CP-02.png) |
| CP-03 | Funcional | `GET /api/v1/users/me` | Perfil del usuario autenticado | 200, correo y nombre | 200 | PASS | [CP-03](evidencias/CP-03.png) |
| CP-04 | Funcional | `GET /api/v1/dictionary` | Listado completo del diccionario | 200, arreglo con ≥ 4 señas | 200 | PASS | [CP-04](evidencias/CP-04.png) |
| CP-05 | Funcional | `POST /api/v1/history` | Guardar una traducción | 201, `id`, `status=SUCCESS` | 201 | PASS | [CP-05](evidencias/CP-05.png) |
| CP-06 | Funcional | `GET /api/v1/history/me?page=0&size=5` | Historial paginado del usuario | 200, `content[]` y total ≥ 1 | 200 | PASS | [CP-06](evidencias/CP-06.png) |
| CP-07 | Funcional | `DELETE /api/v1/history/{id}` | Eliminar la entrada creada en CP-05 | 204 sin cuerpo | 204 | PASS | [CP-07](evidencias/CP-07.png) |
| CP-08 | Validación | `POST /api/v1/auth/register` | Correo inválido y contraseña de 3 caracteres | 400 con `messages.email` y `messages.password` | 400 | PASS | [CP-08](evidencias/CP-08.png) |
| CP-09 | Validación | `POST /api/v1/auth/login` | Falta el campo `password` | 400 con `messages.password` | 400 | PASS | [CP-09](evidencias/CP-09.png) |
| CP-10 | Validación | `POST /api/v1/history` | `inputText` vacío y salida de 1001 caracteres | 400 con errores por campo | 400 | PASS | [CP-10](evidencias/CP-10.png) |
| CP-11 | Validación | `GET /api/v1/history/me?page=-1&size=500` | Paginación fuera de rango | 400 con `messages.page` y `messages.size` | 400 | PASS | [CP-11](evidencias/CP-11.png) |
| CP-12 | Validación | `POST /api/v1/history` | JSON truncado | 400 genérico, sin detalle del parser | 400 | PASS | [CP-12](evidencias/CP-12.png) |
| CP-13 | Lógica | `POST /api/v1/auth/register` | Correo ya registrado | 400, mensaje controlado de duplicado | 400 | PASS | [CP-13](evidencias/CP-13.png) |
| CP-14 | Lógica | `GET /api/v1/dictionary/{uuid-inexistente}` | Seña inexistente | 404 | 404 | PASS | [CP-14](evidencias/CP-14.png) |
| CP-15 | Lógica | `DELETE /api/v1/history/{uuid-inexistente}` | Entrada inexistente | 404 | 404 | PASS | [CP-15](evidencias/CP-15.png) |
| CP-16 | Lógica | `GET /api/v1/users/{uuid-inexistente}/profile` | Usuario inexistente | 404 | 404 | PASS | [CP-16](evidencias/CP-16.png) |
| CP-17 | Seguridad | `GET /api/v1/dictionary` | Sin cabecera `Authorization` | 401 JSON | 401 | PASS | [CP-17](evidencias/CP-17.png) |
| CP-18 | Seguridad | `GET /api/v1/dictionary` | JWT con firma alterada | 401 | 401 | PASS | [CP-18](evidencias/CP-18.png) |
| CP-19 | Seguridad | `GET /api/v1/dictionary` | JWT firmado pero expirado | 401 | 401 | PASS | [CP-19](evidencias/CP-19.png) |
| CP-20 | Seguridad | `GET /api/v1/dictionary?search=' OR 1=1 --` | Intento de inyección SQL | 200, arreglo vacío, sin error SQL | 200 | PASS | [CP-20](evidencias/CP-20.png) |
| CP-21 | Seguridad | `POST /api/v1/history` | Texto con `<script>` y `onerror` | 201, se almacena como texto y no rompe el servicio | 201 | PASS | [CP-21](evidencias/CP-21.png) |
| CP-22 | REST | `OPTIONS /api/v1/dictionary` | Preflight CORS desde `http://localhost:5173` | 200 y `Access-Control-Allow-Origin` | 200 | PASS | [CP-22](evidencias/CP-22.png) |
| CP-23 | REST | `PUT /api/v1/history` | Verbo no soportado | 405 | 405 | PASS | [CP-23](evidencias/CP-23.png) |
| CP-24 | REST | `GET /api/v1/dictionary` × 5 | `Content-Type` y latencia | `application/json`; mediana < 2000 ms | 200; mediana 16 ms | PASS | [CP-24](evidencias/CP-24.png) |
| CP-25 | Seguridad | `DELETE /api/v1/history/{id-de-A}` como usuario B | IDOR / control de propiedad | 404 | 404 | PASS | [CP-25](evidencias/CP-25.png) |
| CP-26 | Seguridad | `GET /api/v1/dictionary` con JWT de usuario inexistente | Firma válida, `sub` no registrado | 401 | 401 | PASS | [CP-26](evidencias/CP-26.png) |
| CP-27 | Seguridad | `GET /api/v1/dictionary` con JWT de cuenta deshabilitada | Usuario existe pero `enabled=false` | 401 | 401 | PASS | [CP-27](evidencias/CP-27.png) |

### Detalle de latencia (CP-24)

Cinco ejecuciones consecutivas: 16, 16, 11, 16 y 20 ms. Mediana: **16 ms**, muy por debajo del umbral de 2000 ms.

## 3. Hallazgos reales y correcciones

Las capturas del estado previo están en [`evidencias/antes/`](evidencias/antes/). Se tomaron antes de aplicar los arreglos, contra el mismo perfil QA.

| # | Hallazgo | Evidencia antes | Corrección aplicada | Evidencia después |
|---|---|---|---|---|
| H1 | Los endpoints protegidos sin token respondían **403** en lugar de **401** (no había `AuthenticationEntryPoint`). | [CP-17 antes](evidencias/antes/CP-17.png), [CP-18 antes](evidencias/antes/CP-18.png), [CP-19 antes](evidencias/antes/CP-19.png) | `SecurityConfig` con entry point 401 y `AccessDeniedHandler` 403, ambos con el contrato `CustomErrorResponse`. | [CP-17](evidencias/CP-17.png), [CP-18](evidencias/CP-18.png), [CP-19](evidencias/CP-19.png) |
| H2 | El preflight **CORS** devolvía 403 y el navegador no podía consumir la API desde otro origen. | [CP-22 antes](evidencias/antes/CP-22.png) | `CorsConfigurationSource` configurable con `app.cors.allowed-origins` y `.cors()` en la cadena de seguridad. | [CP-22](evidencias/CP-22.png) |
| H3 | Una seña inexistente devolvía **400** porque `DictionaryService` lanzaba `RuntimeException`. | [CP-14 antes](evidencias/antes/CP-14.png) | `ResourceNotFoundException` → 404. | [CP-14](evidencias/CP-14.png) |
| H4 | El JSON malformado exponía el mensaje interno de Jackson (`JSON parse error... Source: REDACTED`). | [CP-12 antes](evidencias/antes/CP-12.png) | Handler específico de `HttpMessageNotReadableException` con mensaje genérico. | [CP-12](evidencias/CP-12.png) |
| H5 | Un JWT válido de un usuario inexistente producía un error no controlado (la petición terminaba en 403 vacío por el dispatch a `/error`). | [CP-26 antes](evidencias/antes/CP-26.png) | `JwtTokenFilter` captura `UsernameNotFoundException` y limpia el contexto. | [CP-26](evidencias/CP-26.png) |
| H6 | Un JWT válido de una cuenta **deshabilitada** autenticaba correctamente y devolvía datos (200). | [CP-27 antes](evidencias/antes/CP-27.png) | El filtro exige `userDetails.isEnabled()` y las demás banderas de la cuenta. | [CP-27](evidencias/CP-27.png) |
| H7 | El contrato `docs/openapi.yaml` y la colección Postman documentaban `GET /api/v1/` para la bienvenida; la ruta real es `GET /`. | — | Contrato y colección corregidos; `/` es público. | [CP-01](evidencias/CP-01.png) |
| H8 | No existe un modelo de roles funcional: `UserEntity` solo tiene `enabled` y todos los usuarios reciben `ROLE_USER`. | — | Se documenta como limitación. El caso “403 por rol insuficiente” se sustituye por 401/403 de autenticación, IDOR (CP-25) y cuenta deshabilitada (CP-27). | — |

> **Nota sobre H4:** para reproducir el estado previo se desactivó temporalmente
> el handler específico de `HttpMessageNotReadableException`, se reinició el perfil
> QA y se capturó la respuesta real (`JSON parse error: Unexpected end-of-input...`).
> Después se restauró el código y se volvió a compilar; la evidencia final CP-12
> muestra el mensaje genérico.

### Verificaciones transversales

En todos los casos se comprueba que la respuesta **no** contenga: `Exception`, `at com.polet`, `org.postgresql`, `translation_history`, `jdbc:`, `Source:` ni mensajes de parser. Las capturas muestran el resultado de esa aserción.

Además:

- Todas las respuestas exitosas declaran `Content-Type: application/json` (o `application/json;charset=UTF-8` en los errores).
- Los JWT y contraseñas se muestran redactados (`eyJ...REDACTED`, `***`) en las capturas.
- El token expirado, el alterado y el de usuario inexistente se generan con firma HS384 real usando el secreto del perfil QA.
- CP-21 confirma que la API almacena el texto tal cual. La API no renderiza HTML; la sanitización de salida corresponde al cliente. Se documenta como observación, no como fallo del backend.

## 4. Trazabilidad

| Fuente | Ubicación |
|---|---|
| Contrato OpenAPI 3.0 | [`../openapi.yaml`](../openapi.yaml) |
| Colección Postman completa | [`../postman/Panoltly.postman_collection.json`](../postman/Panoltly.postman_collection.json) |
| Entorno Postman QA | [`../postman/Panoltli-qa.postman_environment.json`](../postman/Panoltli-qa.postman_environment.json) |
| Smoke automatizado | [`../postman/Panoltli-qa-smoke.postman_collection.json`](../postman/Panoltli-qa-smoke.postman_collection.json) |
| Casos y aserciones | [`casos.json`](casos.json) |
| Resultados crudos | [`evidencias/resultados.json`](evidencias/resultados.json) |

Todas las rutas de la matriz existen en el contrato OpenAPI y en la colección Postman. Las respuestas de error siguen el esquema `CustomErrorResponse`.

## 5. Cómo reproducir

```powershell
# 1. Dependencias de automatización
npm install
npx playwright install chromium

# 2. API local con perfil QA (H2 en memoria y datos sembrados)
.\gradlew.bat bootRun --args="--spring.profiles.active=qa"

# 3. En otra terminal: matriz completa + capturas + galería
node docs/testing/scripts/tomar-capturas.js

# 4. Smoke complementario con Newman
npx newman run docs/postman/Panoltli-qa-smoke.postman_collection.json `
  -e docs/postman/Panoltli-qa.postman_environment.json `
  --reporters cli,json --reporter-json-export docs/testing/evidencias/newman-report.json
```

Para regenerar solo la evidencia del estado previo (requiere el código sin corregir):

```powershell
node docs/testing/scripts/tomar-capturas.js `
  --out docs/testing/evidencias/antes `
  --only CP-14,CP-17,CP-18,CP-19,CP-22,CP-26,CP-27 `
  --allow-failures --no-gallery
```

## 6. Datos de prueba

El perfil `qa` crea datos deterministas al arrancar (`QaDataSeeder`):

| Cuenta | Correo | Estado |
|---|---|---|
| Principal | `qa.user@panoltli.test` | verificado / habilitado |
| Secundaria | `qa.second@panoltli.test` | verificado / habilitado (IDOR) |
| Pendiente | `qa.pending@panoltli.test` | deshabilitado (CP-27) |

La contraseña es un fixture del perfil de pruebas (`QaPanoltli2026!`), no una credencial de producción. El correo saliente apunta a `localhost:1025`, por lo que no se envían mensajes reales.

## 7. Limitaciones conocidas

1. **Sin roles:** no hay endpoints administrativos ni autorización por rol, por lo que no es posible un caso 403 “por rol insuficiente” real. Se cubre con 401, IDOR y cuenta deshabilitada.
2. **H2 vs PostgreSQL:** el perfil QA usa H2 en modo PostgreSQL. Las consultas derivadas de Spring Data son compatibles, pero no se validan particularidades del motor PostgreSQL/Supabase.
3. **Correo:** los flujos que envían OTP no se prueban de extremo a extremo porque requieren un buzón real; se validan sus reglas de entrada y de negocio.
4. **WebSocket:** `/ws/frames` queda fuera del alcance de esta entrega; se documenta como trabajo futuro.
