@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"

where java >nul 2>nul
if errorlevel 1 (
    echo [ERROR] Java not found. Install JDK 17+ and add it to PATH.
    pause
    exit /b 1
)

where javac >nul 2>nul
if errorlevel 1 (
    if exist "bin\Main.class" (
        echo [INFO] JDK not found. Running the precompiled classes in bin\...
        echo.
        java -cp bin Main
        echo.
        pause
        exit /b 0
    )
    echo [ERROR] JDK not found. Install JDK 17+ to compile the project.
    pause
    exit /b 1
)

if not exist bin mkdir bin

echo Compiling...
javac --release 17 -encoding UTF-8 -d bin src\*.java
if errorlevel 1 (
    echo.
    echo [ERROR] Compilation failed.
    pause
    exit /b 1
)

echo Starting Horus-Safe-Script CLI...
echo.
java -cp bin Main
echo.
pause
