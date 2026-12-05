# Documentación de la API — Panoltli

## 1. Información general

| Campo | Valor |
|---|---|
| Título | Panoltli API |
| Versión | 1.0.0 |
| Descripción | API REST del traductor de Lengua de Senas Mexicana (LSM) de Panoltli. El traductor en tiempo real se comunica por WebSocket y no forma parte de este contrato REST. |
| Servidor desarrollo | http://localhost:8080 |
| Servidor producción | https://panoltli-api.onrender.com (ajustar URL) |

## 2. Seguridad

| Tipo | Detalle |
|---|---|
| Autenticación | JWT Bearer (`Authorization: Bearer <token>`) |
| Endpoints públicos | `/api/auth/**`, `/api/v1/auth/**`, `/ws/**` |
| Endpoints protegidos | `/api/v1/dictionary/**`, `/api/v1/history/**`, `/api/v1/users/**`, `/api/v1/` |
| Documentación | `/v3/api-docs/**`, `/v3/api-docs`, `/v3/api-docs.yaml`, `/swagger-ui/**`, `/swagger-ui.html` |

## 3. Endpoints

### 3.1 Sistema

| Método | Ruta | Operación | Autenticación | Respuestas |
|---|---|---|---|---|
| GET | /api/v1/ | Bienvenida / health check | Protegida (JWT) | 200 |

### 3.2 Autenticación (públicos)

| Método | Ruta | Operación | Respuestas |
|---|---|---|---|
| POST | /api/v1/auth/register | Registro de usuario | 200, 400, 500 |
| POST | /api/v1/auth/verify-otp | Verificación de cuenta con OTP | 200, 400 |
| POST | /api/v1/auth/login | Inicio de sesión | 200, 400 |
| POST | /api/v1/auth/google | Inicio de sesión con Google | 200, 400, 401 |
| POST | /api/v1/auth/forgot-password | Solicitud de recuperación de contraseña | 200, 400 |
| POST | /api/v1/auth/reset-password | Reset de contraseña con OTP | 200, 400 |
| POST | /api/v1/auth/resend-otp | Reenvío del OTP | 200, 400 |

### 3.3 Diccionario (protegido)

| Método | Ruta | Operación | Respuestas |
|---|---|---|---|
| GET | /api/v1/dictionary | Listado de señas | 200, 403 |
| GET | /api/v1/dictionary/{id} | Consulta de seña por ID | 200, 400, 403 |

### 3.4 Historial (protegido)

| Método | Ruta | Operación | Respuestas |
|---|---|---|---|
| POST | /api/v1/history | Guarda una traducción en el historial | 201, 400, 403 |
| GET | /api/v1/history/me | Historial paginado del usuario | 200, 400, 403 |
| DELETE | /api/v1/history/{entryId} | Elimina una entrada del historial | 204, 404, 403 |

### 3.5 Usuarios (protegido)

| Método | Ruta | Operación | Respuestas |
|---|---|---|---|
| GET | /api/v1/users/me | Perfil propio del usuario | 200, 403 |
| POST | /api/v1/users/me/password | Cambio de contraseña propio | 204, 400, 403 |
| GET | /api/v1/users/{id}/profile | Perfil de un usuario por ID | 200, 404, 403 |

## 4. Formato de respuesta de error

| Campo | Tipo | Descripción |
|---|---|---|
| timestamp | string (fecha/hora) | Momento del error |
| status | integer | Código HTTP |
| error | string | Categoría del error |
| message | string | Mensaje descriptivo |
| messages | object (mapa) | Errores de validación por campo (solo en 400 de validación) |

## 5. Documentación interactiva

| Recurso | Ruta |
|---|---|
| Swagger UI | /swagger-ui.html |
| OpenAPI JSON | /v3/api-docs |
| OpenAPI YAML | /v3/api-docs.yaml |
| Colección Postman | /docs/postman/Panoltly.postman_collection.json |

## 6. Nota

El contrato REST documenta los endpoints HTTP. El traductor en tiempo real se comunica por WebSocket (`ws://<host>:8080/ws/frames`) y no forma parte de este contrato OpenAPI.
