@echo off
REM Runs ClipBridge from the jar (run build.bat first).
REM Double-click this twice to get two windows for a one-PC demo.
cd /d "%~dp0"
if not exist dist\ClipBridge.jar call build.bat || exit /b 1
start "" javaw -jar dist\ClipBridge.jar
