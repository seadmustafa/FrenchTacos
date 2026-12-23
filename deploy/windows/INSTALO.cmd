@echo off
chcp 65001 >nul
if not exist "%~dp0skedaret\install.ps1" (
  echo Se pari nxirre ZIP-in: klik i djathte mbi te, "Extract All...", pastaj hap INSTALO nga dosja e re.
  pause
  exit /b 1
)
if "%~1"=="admin" goto install
if not defined FT_FORCE_ELEVATE (
  net session >nul 2>&1
  if not errorlevel 1 goto install
)
set "FT_SELF=%~f0"
powershell -NoProfile -Command "Start-Process -FilePath $env:FT_SELF -ArgumentList admin -Verb RunAs"
if errorlevel 1 pause
exit /b

:install
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0skedaret\install.ps1"
pause
