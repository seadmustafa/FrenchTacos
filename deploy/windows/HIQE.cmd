@echo off
chcp 65001 >nul
net session >nul 2>&1
if errorlevel 1 (
  echo Klik i djathte mbi HIQE, pastaj "Run as administrator".
  pause
  exit /b 1
)
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0skedaret\uninstall.ps1"
pause
