@echo off
chcp 65001 >nul
if not exist "%~dp0skedaret\install.ps1" (
  echo Se pari nxirre ZIP-in: klik i djathte mbi te, "Extract All...", pastaj hap INSTALO nga dosja e re.
  pause
  exit /b 1
)
net session >nul 2>&1
if errorlevel 1 (
  powershell -NoProfile -Command "Start-Process -FilePath $env:ComSpec -ArgumentList '/c', ('\"\"' + $args[0] + '\"\"') -Verb RunAs" "%~f0"
  exit /b
)
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0skedaret\install.ps1"
pause
