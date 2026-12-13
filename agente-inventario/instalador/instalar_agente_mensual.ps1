# ==============================================================================
# Instalador de Auditoría Mensual Automática — Agente Valforyen (Windows 10/11)
# Registra la tarea programada: Valforyen_Auditoria_Hardware_Mensual
# Día 1 de cada mes a las 09:00 AM usando javaw.exe (sin ventana visible).
# ==============================================================================

$ErrorActionPreference = "Stop"

Write-Host "==============================================================" -ForegroundColor Cyan
Write-Host "  Valforyen — Instalador de Agente de Inventario Mensual TI" -ForegroundColor Cyan
Write-Host "  NETCOM Ingenieria S.A.S. (Clinica Giron)" -ForegroundColor Cyan
Write-Host "==============================================================" -ForegroundColor Cyan
Write-Host ""

# 1. Validar permisos de Administrador
$identidad = [Security.Principal.WindowsIdentity]::GetCurrent()
$principal = New-Object Security.Principal.WindowsPrincipal($identidad)
if (-not $principal.IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)) {
    Write-Host "[ERROR] Este instalador requiere permisos de Administrador." -ForegroundColor Red
    Write-Host "Ejecuta 'instalar_agente_mensual.bat' (o PowerShell como Administrador)." -ForegroundColor Yellow
    exit 1
}

# 2. Verificar Java 21 (java / javaw)
$javaCmd = Get-Command java.exe -ErrorAction SilentlyContinue
$javawCmd = Get-Command javaw.exe -ErrorAction SilentlyContinue
if (-not $javaCmd -or -not $javawCmd) {
    Write-Host "[ERROR] No se encontro Java 21 en el PATH del sistema." -ForegroundColor Red
    Write-Host "Instala Eclipse Temurin JDK 21 (x64) y vuelve a ejecutar este instalador." -ForegroundColor Yellow
    exit 1
}

$versionSalida = (& $javaCmd.Source -version 2>&1) -join " "
Write-Host "[OK] Java detectado: $versionSalida" -ForegroundColor Green
if ($versionSalida -notmatch '"21\.') {
    Write-Host "[AVISO] Se recomienda Java 21 LTS. Se continuara con el ejecutable detectado: $($javawCmd.Source)" -ForegroundColor Yellow
}

# 3. Ubicar JAR empaquetado y archivo agente.properties
$dirInstalador = Split-Path -Parent $MyInvocation.MyCommand.Path
$dirAgente = Split-Path -Parent $dirInstalador
$jarOrigen = Join-Path $dirAgente "target\agente-inventario-1.0.0.jar"
$configOrigen = Join-Path $dirAgente "agente.properties"
$configEjemplo = Join-Path $dirAgente "agente.properties.example"

if (-not (Test-Path $jarOrigen)) {
    Write-Host "[ERROR] No se encontro el JAR del agente en: $jarOrigen" -ForegroundColor Red
    Write-Host "Compilalo primero desde la raiz del proyecto con:" -ForegroundColor Yellow
    Write-Host "  .\mvnw.cmd -f agente-inventario\pom.xml clean package" -ForegroundColor White
    exit 1
}

# 4. Copiar archivos a C:\Program Files\ValforyenAgente\
$dirDestino = "C:\Program Files\ValforyenAgente"
if (-not (Test-Path $dirDestino)) {
    New-Item -ItemType Directory -Path $dirDestino -Force | Out-Null
}

$jarDestino = Join-Path $dirDestino "agente-inventario-1.0.0.jar"
$configDestino = Join-Path $dirDestino "agente.properties"

Copy-Item -Path $jarOrigen -Destination $jarDestino -Force
Write-Host "[OK] JAR copiado a: $jarDestino" -ForegroundColor Green

if (Test-Path $configOrigen) {
    Copy-Item -Path $configOrigen -Destination $configDestino -Force
    Write-Host "[OK] Configuracion agente.properties copiada a: $configDestino" -ForegroundColor Green
} elseif (-not (Test-Path $configDestino)) {
    if (Test-Path $configEjemplo) {
        Copy-Item -Path $configEjemplo -Destination $configDestino -Force
        Write-Host "[AVISO] No se encontro 'agente.properties' personalizado." -ForegroundColor Yellow
        Write-Host "Se copio la plantilla a: $configDestino" -ForegroundColor Yellow
        Write-Host "IMPORTANTE: Edita ese archivo con las credenciales reales y la URL del servidor." -ForegroundColor Yellow
    }
} else {
    Write-Host "[OK] Se conserva la configuracion existente en: $configDestino" -ForegroundColor Green
}

# 5. Registrar tarea programada mensual en Windows Task Scheduler (schtasks)
$nombreTarea = "Valforyen_Auditoria_Hardware_Mensual"
$comandoTarea = "`"$($javawCmd.Source)`" -jar `"$jarDestino`" --auto --config=`"$configDestino`""

Write-Host ""
Write-Host "Registrando tarea programada mensual '$nombreTarea' (dia 1 de cada mes a las 09:00)..." -ForegroundColor Cyan

$schtasksArgs = @(
    "/Create",
    "/F",
    "/TN", $nombreTarea,
    "/TR", $comandoTarea,
    "/SC", "MONTHLY",
    "/D", "1",
    "/ST", "09:00",
    "/RL", "HIGHEST"
)

& schtasks.exe @schtasksArgs
if ($LASTEXITCODE -ne 0) {
    Write-Host "[ERROR] No fue posible registrar la tarea en Windows Task Scheduler." -ForegroundColor Red
    exit 1
}

Write-Host ""
Write-Host "==============================================================" -ForegroundColor Green
Write-Host "  INSTALACION COMPLETADA CON EXITO" -ForegroundColor Green
Write-Host "  Tarea:     $nombreTarea" -ForegroundColor Green
Write-Host "  Horario:   Dia 1 de cada mes a las 09:00 AM" -ForegroundColor Green
Write-Host "  Carpeta:   $dirDestino" -ForegroundColor Green
Write-Host "  Log local: $dirDestino\agente-inventario.log" -ForegroundColor Green
Write-Host "==============================================================" -ForegroundColor Green
Write-Host ""
Write-Host "Para probar la ejecucion automatica ahora mismo, ejecuta:" -ForegroundColor Cyan
Write-Host "  schtasks /Run /TN $nombreTarea" -ForegroundColor White
