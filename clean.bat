@echo off
setlocal
cd /d "%~dp0"
title Atmosphere - Clean
call gradlew.bat clean
if errorlevel 1 (echo Clean failed.& pause& exit /b 1)
echo Build outputs removed.
pause
