# Documentación de la API — Panoltli (Practica U4)

## Descripcion

Este documento complementa la practica de Documentacion de API con Spring Boot.
Describe como levantar la documentacion interactiva, regenerar el contrato OpenAPI
3.0 y probar los endpoints, de forma que cualquier integrante del equipo pueda
reproducirlo con solo unos pasos.

## Requisitos previos

- Java 21 (toolchain del proyecto).
- Gradle Wrapper incluido en el repositorio (`gradlew.bat` / `gradlew`).
- Backend de Panoltli corriendo en `http://localhost:8080`.
- Base de datos configurada via archivo `.env` (Supabase) y credenciales de mail/Google.

## 1. Levantar el backend

Desde la raiz del proyecto:

```powershell
.\gradlew.bat bootRun
```

Esperar hasta ver en consola:

```text
Started PanoltliApplication in ... seconds
Panoltli API running at: http://localhost:8080
Diccionario cargado: ... se�as ...
```

El backend arranca en el puerto `8080` (configurable en `src/main/resources/application.properties`).

## 2. Swagger UI (documentacion interactiva)

Una vez levantado el backend:

```text
http://localhost:8080/swagger-ui.html
```

- Redirige a `http://localhost:8080/swagger-ui/index.html`.
- Desde la UI se puede probar cada operacion con **Try it out**.
- Para endpoints protegidos: en la pestana **Authorize`, pegar el JWT obtenido en
  `POST /api/v1/auth/login` (o `verify-otp` / `google`).

## 3. Especificacion OpenAPI 3.0 (JSON / YAML)

- JSON: `http://localhost:8080/v3/api-docs`
- YAML: `http://localhost:8080/v3/api-docs.yaml`
- Archivo versionado en el repositorio: `docs/openapi.yaml`

Regenerar el archivo dentro del repo (tras levantar el backend):

```powershell
.\gradlew.bat bootRun
curl.exe -s http://localhost:8080/v3/api-docs.yaml -o docs/openapi.yaml
```

## 4. Coleccion Postman

- Coleccion: `docs/postman/Panoltly.postman_collection.json`
- Ambientes: `docs/postman/Panoltli-dev.postman_environment.json` y
  `docs/postman/Panoltli-prod.postman_environment.json`

Pasos:

1. Importar la coleccion en Postman.
2. Seleccionar el entorno `Panoltli Dev` (o `Panoltli Prod`).
3. Ejecutar `Login`; el script de test guarda el JWT en la variable `token`.
4. Los requests protegidos usan el Bearer automaticamente.

## 5. Documentacion general de la API

| Seccion | Contenido |
|---|---|
| Informacion general | Titulo, version, descripcion, servidores. |
| Seguridad | JWT Bearer y endpoints publicos/protegidos. |
| Endpoints | Tablas por grupo: Sistema, Autenticacion, Diccionario, Historial, Usuarios. |
| Formato de error | Campos `timestamp`, `status`, `error`, `message`, `messages`. |
| Documentacion interactiva | Swagger UI, OpenAPI JSON/YAML, Postman. |
| Nota | WebSocket no forma parte del contrato REST. |

## 6. Cierre

Con esto queda cubierto el entregable de la practica: contrato OpenAPI generado,
documentacion interactiva funcional y coleccion para Postman.
