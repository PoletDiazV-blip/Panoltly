param(
    [int]$Port = 8080
)

# Arranca Panoltli con el perfil QA local (H2 en memoria, datos sembrados).
# Uso: .\docs\testing\scripts\run-qa.ps1
$env:QA_PORT = $Port

Write-Host "Iniciando Panoltli con perfil qa en http://localhost:$Port ..."
Write-Host "Base de datos: H2 en memoria (se reinicia en cada arranque)."
Write-Host "Detener con Ctrl+C."

& "$PSScriptRoot\..\..\..\gradlew.bat" bootRun --args="--spring.profiles.active=qa"
