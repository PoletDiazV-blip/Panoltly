# Documentación de la API — Panoltli (U4)

## Swagger UI
- UI: http://localhost:8080/swagger-ui.html
- JSON: http://localhost:8080/v3/api-docs
- YAML: http://localhost:8080/v3/api-docs.yaml

## Regenerar el contrato
```powershell
.\gradlew.bat bootRun
curl.exe -s http://localhost:8080/v3/api-docs.yaml -o docs/openapi.yaml
```

## Postman
1. Importar `docs/postman/Panoltly.postman_collection.json`.
2. Importar `docs/postman/Panoltly-dev.postman_environment.json` y seleccionarlo.
3. Ejecutar **Login**: el script guarda el JWT en `{{token}}`.
4. Los demás requests usan el Bearer automáticamente.
