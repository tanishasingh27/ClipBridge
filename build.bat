@echo off
REM ============================================================
REM  Compiles ClipBridge and creates dist\ClipBridge.jar
REM ============================================================
cd /d "%~dp0"

REM ---- Find the real JDK folder (Oracle installer only puts java/javac on PATH, not jar/jpackage) ----
for /f "tokens=2 delims==" %%i in ('java -XshowSettings:properties -version 2^>^&1 ^| findstr /c:"java.home"') do set "JDK_HOME=%%i"
set "JDK_HOME=%JDK_HOME:~1%"
if not exist "%JDK_HOME%\bin\jar.exe" (
  echo Could not find jar.exe in "%JDK_HOME%\bin"
  goto :error
)
set "PATH=%JDK_HOME%\bin;%PATH%"
echo Using JDK: %JDK_HOME%

if exist out  rmdir /s /q out
if exist dist rmdir /s /q dist
mkdir out
mkdir dist

echo Compiling...
javac --release 21 -encoding UTF-8 -d out src\clipbridge\*.java
if errorlevel 1 goto :error

copy /y src\clipbridge\logo.png out\clipbridge\ >nul

echo Creating jar...
jar --create --file dist\ClipBridge.jar --main-class clipbridge.ClipBridge -C out .
if errorlevel 1 goto :error

echo.
echo BUILD OK  -^>  dist\ClipBridge.jar
exit /b 0

:error
echo.
echo BUILD FAILED
exit /b 1
