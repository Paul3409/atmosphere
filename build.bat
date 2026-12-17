@echo off
setlocal
cd /d "%~dp0"
title Atmosphere - Build
echo ========================================
echo          ATMOSPHERE - BUILD
echo ========================================
echo.
if not exist "gradle\wrapper\gradle-wrapper.jar" (
  echo Gradle Wrapper is missing. Bootstrapping it automatically...
  powershell -NoProfile -ExecutionPolicy Bypass -File ".\tools\bootstrap-wrapper.ps1"
  if errorlevel 1 goto failed
)
call gradlew.bat build
if errorlevel 1 goto failed
echo.
echo BUILD SUCCESSFUL
echo Output: build\libs\
pause
exit /b 0
:failed
echo.
echo BUILD FAILED. See the Gradle error output above.
pause
exit /b 1
