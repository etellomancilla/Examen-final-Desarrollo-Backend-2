# Levanta los 4 microservicios y el API Gateway de PetSalud (Windows PowerShell).
# Uso: powershell -ExecutionPolicy Bypass -File .\iniciar-todo.ps1
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

if (-not $env:JWT_SECRET) {
    $bytes = New-Object byte[] 48
    [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    $env:JWT_SECRET = [Convert]::ToBase64String($bytes)
    Write-Host "JWT_SECRET no definido: se generó una clave aleatoria para esta ejecución."
}

$servicios = @(@("ms-usuarios", 8081), @("ms-clinica", 8082), @("ms-comercial", 8083), @("ms-fidelizacion", 8084), @("api-gateway", 8080))

if (-not (Get-ChildItem "ms-usuarios\target\*-exec.jar" -ErrorAction SilentlyContinue)) {
    Write-Host "Compilando el proyecto (sin pruebas)..."
    .\mvnw.cmd -q -DskipTests package
}

New-Item -ItemType Directory -Force -Path logs | Out-Null
foreach ($s in $servicios) {
    $jar = (Get-ChildItem "$($s[0])\target\*-exec.jar").FullName
    Start-Process -FilePath "java" -ArgumentList "-jar", "`"$jar`"" -RedirectStandardOutput "logs\$($s[0]).log" `
        -RedirectStandardError "logs\$($s[0]).err.log" -WindowStyle Hidden
    Write-Host "Iniciando $($s[0]) en el puerto $($s[1])"
}

Write-Host "Esperando que los servicios respondan..."
foreach ($s in $servicios) {
    for ($i = 0; $i -lt 60; $i++) {
        try { Invoke-WebRequest -UseBasicParsing "http://localhost:$($s[1])/actuator/health" | Out-Null; Write-Host "  $($s[0]): UP"; break }
        catch { Start-Sleep -Seconds 1 }
    }
}
Write-Host ""
Write-Host "API Gateway: http://localhost:8080/api"
Write-Host "Swagger UI:  http://localhost:8080/swagger-ui.html"
Write-Host "Para detener: cerrar los procesos java (Get-Process java | Stop-Process)"
