@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0"
title Valforyen - Agente Local de Inventario (Windows)

echo ========================================================================
echo   PLATAFORMA VALFORYEN — Agente Local de Inventario de Hardware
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

set "JAR_AGENTE=agente-inventario\target\agente-inventario-1.0.0.jar"

if not exist "%JAR_AGENTE%" (
    echo [INFO] El ejecutable del agente aun no existe. Compilando automaticamente...
    echo.
    call mvnw.cmd -f agente-inventario\pom.xml package
    if %errorlevel% neq 0 (
        echo.
        echo [ERROR] Fallo la compilacion del Agente de Inventario.
        pause
        exit /b 1
    )
)

echo [OK] Abriendo ventana del Agente Local de Inventario...
echo      Asegurate de que el Portal Web este corriendo en http://localhost:8080
echo.
java -jar "%JAR_AGENTE%"
if %errorlevel% neq 0 (
    echo.
    echo [AVISO] El agente finalizo con codigo %errorlevel%.
    pause
)
