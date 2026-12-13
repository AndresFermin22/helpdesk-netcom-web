@echo off
chcp 65001 >nul
title Valforyen - Desinstalador Agente de Inventario Mensual

net session >nul 2>&1
if %errorlevel% neq 0 (
    echo Solicitando permisos de Administrador para eliminar la tarea mensual...
    powershell -NoProfile -Command "Start-Process -FilePath '%~f0' -Verb RunAs"
    exit /b
)

echo Eliminando tarea programada Valforyen_Auditoria_Hardware_Mensual...
schtasks /Delete /TN "Valforyen_Auditoria_Hardware_Mensual" /F

if %errorlevel% equ 0 (
    echo [OK] La tarea programada fue eliminada correctamente.
) else (
    echo [AVISO] La tarea no existia o ya habia sido eliminada.
)

echo.
echo Nota: Si tambien deseas borrar los archivos instalados, elimina manualmente:
echo   C:\Program Files\ValforyenAgente\
echo.
pause
