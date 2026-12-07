@echo off
cd /d "%~dp0"
java -jar dist\app.jar %*
if errorlevel 1 pause
