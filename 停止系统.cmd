@echo off
chcp 65001 >nul
title My LabFlow - Stop
"%SystemRoot%\System32\WindowsPowerShell\v1.0\powershell.exe" -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\stop-labflow.ps1"
echo.
pause
