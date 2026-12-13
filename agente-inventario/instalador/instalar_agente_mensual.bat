@echo off
chcp 65001 >nul
title Valforyen - Instalador Agente de Inventario Mensual

net session >nul 2>&1
if %errorlevel% neq 0 (
    echo Solicitando permisos de Administrador para registrar la tarea mensual...
    powershell -NoProfile -Command "Start-Process -FilePath '%~f0' -Verb RunAs"
    exit /b
)

echo Ejecutando instalador del Agente Mensual Valforyen...
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0instalar_agente_mensual.ps1"
echo.
pause
