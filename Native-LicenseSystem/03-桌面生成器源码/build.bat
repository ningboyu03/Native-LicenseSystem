@echo off
chcp 65001 >nul
echo ========================================
echo   透明卡密生成器 - 编译脚本
echo ========================================
echo.

set PROJECT_DIR=%~dp0
set SRC_DIR=%PROJECT_DIR%src
set OUT_DIR=%PROJECT_DIR%out

if not exist "%OUT_DIR%" mkdir "%OUT_DIR%"

echo [1/2] 正在编译 Java 源文件...
javac -encoding UTF-8 -d "%OUT_DIR%" -sourcepath "%SRC_DIR%" "%SRC_DIR%\com\license\Main.java"

if %errorlevel% neq 0 (
    echo.
    echo [错误] 编译失败，请检查上方错误信息。
    pause
    exit /b 1
)

echo [2/2] 编译成功！输出目录: %OUT_DIR%
echo.
echo 运行程序请执行: run.bat
echo.
pause
