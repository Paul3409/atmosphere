@echo off
setlocal
cd /d "%~dp0"
title Atmosphere - Development Client
if not exist "gradle\wrapper\gradle-wrapper.jar" (
  echo Gradle Wrapper is missing. Bootstrapping it automatically...
  powershell -NoProfile -ExecutionPolicy Bypass -File ".\tools\bootstrap-wrapper.ps1"
  if errorlevel 1 (echo Wrapper bootstrap failed.& pause& exit /b 1)
)
call gradlew.bat runClient
if errorlevel 1 (echo Client launch failed.& pause& exit /b 1)
