@echo off
setlocal
cd /d "%~dp0"
title Atmosphere - Setup
echo ========================================
echo          ATMOSPHERE - SETUP
echo ========================================
echo.
where java >nul 2>nul
if errorlevel 1 (echo ERROR: Install a 64-bit JDK 21 and add it to PATH.& pause& exit /b 1)
java -version 2>&1 | findstr /C:"21." >nul
if errorlevel 1 (echo ERROR: Java 21 is required.& java -version& pause& exit /b 1)
if not exist gradle\wrapper\gradle-wrapper.jar (
  echo Downloading the official Gradle Wrapper bootstrap file...
  powershell -NoProfile -ExecutionPolicy Bypass -File tools\bootstrap-wrapper.ps1
  if errorlevel 1 goto failed
)
call gradlew.bat --version
if errorlevel 1 goto failed
echo Setup check completed.
pause
exit /b 0
:failed
echo Setup failed. Check the output above.
pause
exit /b 1
