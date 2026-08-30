@echo off
chcp 65001 >nul
setlocal

set JAVA_HOME=C:\Users\yu135\.jdks\jdk-21.0.12.1+1
set PATH=%JAVA_HOME%\bin;%PATH%

cd /d "%~dp0"

echo ========================================
echo   透明卡密生成器 - APK构建脚本
echo ========================================
echo.
echo [1/2] 构建 Debug APK...
call gradlew.bat assembleDebug --no-daemon

if %errorlevel% neq 0 (
    echo.
    echo [错误] 构建失败！
    pause
    exit /b 1
)

echo.
echo [2/2] 复制APK到项目根目录...
copy /Y "app\build\outputs\apk\debug\app-debug.apk" "透明卡密生成器_v1.0_debug.apk" >nul

echo.
echo ========================================
echo   构建成功！
echo   APK: 透明卡密生成器_v1.0_debug.apk
echo ========================================
pause
