# ==============================================================================
# Lanzador Unificado de los 3 Microservicios — MultiTienda BexAI (DSY1105)
# Levanta ms-usuarios (8081), ms-productos (8082) y ms-movimientos (8083)
# y configura automaticamente "adb reverse" si hay un celular conectado por USB.
# ==============================================================================

$ErrorActionPreference = "Continue"
$RootDir = $PSScriptRoot

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "  MultiTienda BexAI — Iniciando 3 Microservicios Spring Boot" -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

# 1. Detectar JAVA_HOME (si no existe en el sistema, usar el JBR integrado de Android Studio)
$JbrPath = "C:\Program Files\Android\Android Studio\jbr"
if (-not $env:JAVA_HOME -or -not (Test-Path "$env:JAVA_HOME\bin\java.exe")) {
    if (Test-Path "$JbrPath\bin\java.exe") {
        $env:JAVA_HOME = $JbrPath
        Write-Host "[OK] Usando JDK integrado de Android Studio: $env:JAVA_HOME" -ForegroundColor Green
    } else {
        Write-Host "[AVISO] JAVA_HOME no detectado. Gradle/Maven intentaran usar Java del PATH." -ForegroundColor Yellow
    }
} else {
    Write-Host "[OK] Usando JAVA_HOME del sistema: $env:JAVA_HOME" -ForegroundColor Green
}

# 2. Levantar los 3 microservicios en ventanas independientes
$MsUsuariosDir = Join-Path $RootDir "ms-usuarios"
$MsProductosDir = Join-Path $RootDir "ms-productos"
$MsMovimientosDir = Join-Path $RootDir "ms-movimientos"

Write-Host "`n[1/3] Iniciando ms-usuarios (Patricio) en puerto 8081..." -ForegroundColor White
Start-Process powershell -ArgumentList @(
    "-NoExit",
    "-Command",
    "`$Host.UI.RawUI.WindowTitle = 'MS-1: ms-usuarios (Puerto 8081)'; `$env:JAVA_HOME = '$env:JAVA_HOME'; Set-Location '$MsUsuariosDir'; .\gradlew.bat bootRun"
)

Write-Host "[2/3] Iniciando ms-productos (Daniel) en puerto 8082..." -ForegroundColor White
Start-Process powershell -ArgumentList @(
    "-NoExit",
    "-Command",
    "`$Host.UI.RawUI.WindowTitle = 'MS-2: ms-productos (Puerto 8082)'; `$env:JAVA_HOME = '$env:JAVA_HOME'; Set-Location '$MsProductosDir'; .\mvnw.cmd spring-boot:run"
)

Write-Host "[3/3] Iniciando ms-movimientos (Angelo) en puerto 8083..." -ForegroundColor White
Start-Process powershell -ArgumentList @(
    "-NoExit",
    "-Command",
    "`$Host.UI.RawUI.WindowTitle = 'MS-3: ms-movimientos (Puerto 8083)'; `$env:JAVA_HOME = '$env:JAVA_HOME'; Set-Location '$MsMovimientosDir'; .\gradlew.bat bootRun"
)

# 3. Configurar puente USB automatico (adb reverse) si hay un celular fisico conectado
$AdbPath = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
if (-not (Test-Path $AdbPath)) {
    $AdbCmd = Get-Command adb -ErrorAction SilentlyContinue
    if ($AdbCmd) { $AdbPath = $AdbCmd.Source } else { $AdbPath = $null }
}

Write-Host "`nVerificando dispositivos Android conectados por USB (adb reverse)..." -ForegroundColor Cyan
if ($AdbPath) {
    $DevicesOutput = & $AdbPath devices
    $ConnectedDevices = $DevicesOutput | Select-String -Pattern "\tdevice$"
    if ($ConnectedDevices.Count -gt 0) {
        & $AdbPath reverse tcp:8081 tcp:8081 | Out-Null
        & $AdbPath reverse tcp:8082 tcp:8082 | Out-Null
        & $AdbPath reverse tcp:8083 tcp:8083 | Out-Null
        Write-Host "[OK] Puente USB activo (adb reverse) para puertos 8081, 8082 y 8083." -ForegroundColor Green
        Write-Host "     El celular fisico puede conectarse directo a http://127.0.0.1:8081-8083" -ForegroundColor Green
    } else {
        Write-Host "[INFO] No se detecto celular/emulador activo ahora. Si conectas un celular luego," -ForegroundColor Yellow
        Write-Host "       ejecuta: adb reverse tcp:8081 tcp:8081 ; adb reverse tcp:8082 tcp:8082 ; adb reverse tcp:8083 tcp:8083" -ForegroundColor Yellow
    }
} else {
    Write-Host "[INFO] adb.exe no encontrado en el SDK por defecto (solo necesario para celular fisico por USB)." -ForegroundColor Yellow
}

Write-Host "`n==========================================================" -ForegroundColor Cyan
Write-Host "  Microservicios iniciados en ventanas separadas:" -ForegroundColor Green
Write-Host "  - ms-usuarios    -> http://localhost:8081/api/usuarios  (H2: /h2-console)"
Write-Host "  - ms-productos   -> http://localhost:8082/api/productos (H2: /h2-console)"
Write-Host "  - ms-movimientos -> http://localhost:8083/api/movimientos (H2: /h2-console)"
Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "Para detenerlos, simplemente cierra las 3 ventanas de consola." -ForegroundColor Gray
