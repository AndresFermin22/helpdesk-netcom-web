@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0"
title Valforyen - Portal Web de Soporte TI e Inventario

echo ========================================================================
echo   PLATAFORMA VALFORYEN — Mesa de Ayuda e Inventario TI
echo   NETCOM Ingenieria S.A.S. (Clinica Giron)
echo ========================================================================
echo.

where java >nul 2>&1
if %errorlevel% neq 0 (
    echo [ERROR] No se encontro Java instalado en este equipo.
    echo Instala Eclipse Temurin JDK 21 ^(64 bits^) y vuelve a intentarlo.
    echo.
    pause
    exit /b 1
)

java -version 2>&1 | findstr /C:"\"21." >nul
if %errorlevel% neq 0 (
    echo [AVISO] Se recomienda Java 21 LTS. Version detectada:
    java -version
    echo.
)

if not exist "src\main\resources\application-local.properties" (
    echo [ATENCION] Falta el archivo de conexion local a MySQL:
    echo   src\main\resources\application-local.properties
    echo.
    echo Pasos rapidos:
    echo   1. Abre la carpeta src\main\resources\
    echo   2. Copia el archivo "application-local.properties.example"
    echo   3. Renombra la copia como "application-local.properties"
    echo   4. Vuelve a ejecutar este lanzador.
    echo.
    pause
    exit /b 1
)

echo [OK] Archivo de credenciales locales detectado.
echo [OK] Iniciando servidor Spring Boot...
echo.
echo Cuando finalice el arranque, abre tu navegador en:
echo   - Este equipo:     http://localhost:8080/login
echo   - Celular ^(Wi-Fi^): http://^<IP_DE_ESTE_PC^>:8080/login
echo.
echo Para detener el servidor, presiona Ctrl + C en esta ventana.
echo ========================================================================
echo.

call mvnw.cmd spring-boot:run
echo.
pause
