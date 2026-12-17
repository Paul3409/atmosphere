@echo off
setlocal
cd /d "%~dp0"
title Atmosphere - Build
echo ========================================
echo          ATMOSPHERE - BUILD
echo ========================================
echo.
call gradlew.bat build
if errorlevel 1 goto failed
echo BUILD SUCCESSFUL
echo Output: build\libs\
pause
exit /b 0
:failed
echo BUILD FAILED. See the Gradle error output above.
pause
exit /b 1
