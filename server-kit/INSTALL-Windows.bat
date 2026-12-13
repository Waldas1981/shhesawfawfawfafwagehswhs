@echo off
setlocal
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0install-windows.ps1"
if errorlevel 1 echo Setup did not finish successfully. Read the message above and try again.
echo.
pause
