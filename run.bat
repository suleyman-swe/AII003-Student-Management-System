@echo off
setlocal
cd /d "%~dp0"
if not exist out mkdir out
javac --release 17 -encoding UTF-8 -d out src\*.java tests\*.java
if errorlevel 1 exit /b 1
if /i "%~1"=="test" (
    java -cp out StudentApiTest %2
) else if /i "%~1"=="demo" (
    java -cp out Main
) else (
    java -cp out StudentApi %*
)
