@echo off
rem Compiles the project and runs every test.
rem The tests run inside build\testrun, so your real data folder is never touched.
cd /d "%~dp0"
if exist build rmdir /s /q build
mkdir build\classes
mkdir build\testrun
javac -d build\classes -sourcepath hospitalSystem test\Check.java test\TestFixture.java test\ManagementTest.java test\AppointmentTest.java test\PharmacyTest.java test\BillingTest.java test\AuthorizationTest.java test\RunAllTests.java
if errorlevel 1 (
  echo.
  echo Compile failed. Is the JDK installed ^(javac on your PATH^)?
  pause
  exit /b 1
)
cd build\testrun
java -cp ..\classes test.RunAllTests
cd ..\..
pause
