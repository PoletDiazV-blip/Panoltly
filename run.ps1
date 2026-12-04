Clear-Host
Write-Host "=== CARGANDO VARIABLES DESDE .ENV ===" -ForegroundColor Cyan

Get-Content .env | ForEach-Object {
    if ($_ -match '^\s*([^#\s][^=]*)=(.*)$') {
        $name = $matches[1].Trim()
        $value = $matches[2].Trim()
        [Environment]::SetEnvironmentVariable($name, $value, "Process")
        Write-Host "Cargado: $name" -ForegroundColor Green
    }
}

Write-Host "=== INICIANDO SPRING BOOT CON GRADLE ===" -ForegroundColor Cyan
.\gradlew bootRun
