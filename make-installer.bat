@echo off
REM ============================================================
REM  Builds the Windows installer:  installer\ClipBridge-1.0.0.exe
REM  Needs: JDK (has jpackage) + WiX Toolset 3.14 installed.
REM ============================================================
cd /d "%~dp0"

call build.bat
if errorlevel 1 exit /b 1

if exist installer rmdir /s /q installer

echo.
echo Creating installer (takes about a minute)...
jpackage --type exe ^
  --name ClipBridge ^
  --app-version 1.0.0 ^
  --vendor "Tanisha - Roll 263" ^
  --description "ClipBridge - LAN Clipboard Sharing" ^
  --input dist ^
  --main-jar ClipBridge.jar ^
  --main-class clipbridge.ClipBridge ^
  --icon resources\clipbridge.ico ^
  --win-shortcut ^
  --win-menu ^
  --win-menu-group "ClipBridge" ^
  --win-dir-chooser ^
  --win-per-user-install ^
  --dest installer

if not errorlevel 1 (
  echo.
  echo INSTALLER READY  -^>  installer\ClipBridge-1.0.0.exe
  exit /b 0
)

echo.
echo Installer failed (usually WiX is missing). Making a portable app instead...
jpackage --type app-image ^
  --name ClipBridge ^
  --app-version 1.0.0 ^
  --vendor "Tanisha - Roll 263" ^
  --input dist ^
  --main-jar ClipBridge.jar ^
  --main-class clipbridge.ClipBridge ^
  --icon resources\clipbridge.ico ^
  --dest installer
if errorlevel 1 (
  echo FAILED
  exit /b 1
)
echo.
echo PORTABLE APP READY  -^>  installer\ClipBridge\ClipBridge.exe
echo (Install WiX 3.14 and run this again to get a real installer.)
