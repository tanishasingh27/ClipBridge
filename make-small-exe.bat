@echo off
REM ============================================================
REM  Builds a small ClipBridge installer (well under 10 MB)
REM  Step 1: build.bat          -> dist\ClipBridge.jar
REM  Step 2: Launch4j           -> exe\ClipBridge.exe
REM  Step 3: Inno Setup         -> installer\ClipBridge-Setup-1.0.0.exe
REM  The app uses the Java already installed on the PC (Java 21+).
REM ============================================================
cd /d "%~dp0"

call build.bat
if errorlevel 1 goto :fail

set "L4J=C:\Program Files (x86)\Launch4j\launch4jc.exe"
if not exist "%L4J%" set "L4J=C:\Program Files\Launch4j\launch4jc.exe"
if not exist "%L4J%" goto :nol4j

set "ISCC=C:\Program Files\Inno Setup 7\ISCC.exe"
if not exist "%ISCC%" set "ISCC=C:\Program Files (x86)\Inno Setup 7\ISCC.exe"
if not exist "%ISCC%" set "ISCC=C:\Program Files (x86)\Inno Setup 6\ISCC.exe"
if not exist "%ISCC%" goto :noiscc

if not exist exe mkdir exe
echo.
echo Wrapping jar into exe\ClipBridge.exe ...
"%L4J%" launch4j.xml
if errorlevel 1 goto :fail

echo.
echo Building installer ...
"%ISCC%" ClipBridge-setup.iss
if errorlevel 1 goto :fail

echo.
echo DONE
for %%F in (exe\ClipBridge.exe) do echo   App exe       : %%F  -  %%~zF bytes
for %%F in (installer\ClipBridge-Setup-1.0.0.exe) do echo   Installer exe : %%F  -  %%~zF bytes
exit /b 0

:nol4j
echo Launch4j not found. Install it from launch4j.sourceforge.net and run this again.
exit /b 1

:noiscc
echo Inno Setup not found. Install it from jrsoftware.org/isdl.php and run this again.
exit /b 1

:fail
echo FAILED - copy the error above and send it.
exit /b 1
