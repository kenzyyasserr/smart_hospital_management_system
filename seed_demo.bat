@echo off
rem Fills an EMPTY data folder with demo data (patients, doctors, queue, invoices...).
rem Close the app first. To start over: delete the files inside data\ and run this again.
cd /d "%~dp0"
if not exist build\classes mkdir build\classes
javac -d build\classes -sourcepath hospitalSystem demo\SeedDemoData.java
if errorlevel 1 (
  echo.
  echo Compile failed. Is the JDK installed ^(javac on your PATH^)?
  pause
  exit /b 1
)
java -cp build\classes demo.SeedDemoData
pause
