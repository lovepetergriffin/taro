@echo off
rem Double-click entry for the one-click launcher. All logic lives in start.ps1.
rem This file is intentionally ASCII-only so cmd.exe never mis-parses it.

chcp 65001 >nul
setlocal

set "PS1=%~dp0start.ps1"

if not exist "%PS1%" (
    echo [X] start.ps1 was not found next to this file.
    echo     Expected: %PS1%
    echo.
    pause
    exit /b 1
)

powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%" %*

echo.
pause
endlocal
