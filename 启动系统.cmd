@echo off
chcp 65001 >nul
title My LabFlow - Start
"%SystemRoot%\System32\WindowsPowerShell\v1.0\powershell.exe" -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start-labflow.ps1"
echo.
pause
