@echo off
cd /d "%~dp0"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0Compiler_APK.ps1"
if errorlevel 1 (
  echo La compilation a echoue. Consulte les erreurs ci-dessus.
) else (
  echo Transfere ReveilAdaptatif.apk sur ton telephone Android.
)
pause
