@echo off
setlocal
cd /d "%~dp0"
title Atmosphere - Development Client
call gradlew.bat runClient
if errorlevel 1 (echo Client launch failed.& pause& exit /b 1)
