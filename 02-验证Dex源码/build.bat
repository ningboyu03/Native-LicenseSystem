@echo off
setlocal

set JAVA_HOME=C:\Users\yu135\.jdks\jdk-21.0.12.1+1
set PATH=%JAVA_HOME%\bin;%PATH%
set ANDROID_JAR=D:\Android\AndroidSDK\platforms\android-36\android.jar
set D8=D:\Android\AndroidSDK\build-tools\36.1.0\d8.bat

cd /d "%~dp0"

echo ========================================
echo   License Verify DEX - Build Script
echo ========================================
echo.

if exist build rmdir /s /q build
mkdir build

echo [1/3] Compiling Java sources...
javac -encoding UTF-8 -source 17 -target 17 -cp "%ANDROID_JAR%" -d build src\com\license\verify2\*.java
if %errorlevel% neq 0 (
    echo [ERROR] Compilation failed!
    pause
    exit /b 1
)

echo [2/3] Generating dex with d8...
call "%D8%" --output . --lib "%ANDROID_JAR%" build\com\license\verify2\*.class

if %errorlevel% neq 0 (
    echo [ERROR] Dex generation failed!
    pause
    exit /b 1
)

echo [3/3] Renaming output...
if exist LicenseVerifyV3.dex del /q LicenseVerifyV3.dex
ren classes.dex LicenseVerifyV3.dex

echo.
echo ========================================
echo   Build Success!
echo   Output: LicenseVerifyV3.dex
echo ========================================

