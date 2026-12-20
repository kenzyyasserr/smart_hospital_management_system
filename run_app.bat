@echo off
rem Compiles and starts the application. Keep this file in the project folder so the app uses .\data
cd /d "%~dp0"
if not exist build\classes mkdir build\classes
javac -d build\classes -sourcepath hospitalSystem hospitalSystem\Main.java
if errorlevel 1 (
  echo.
  echo Compile failed. Is the JDK installed ^(javac on your PATH^)?
  pause
  exit /b 1
)
java -cp build\classes Main
