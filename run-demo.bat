@echo off
chcp 65001 > nul
title JSR QA Automation Demo

echo.
echo ===================================================
echo   JSR QA Automation Demo - Starting...
echo ===================================================
echo.

java -version >nul 2>&1
IF ERRORLEVEL 1 (
    echo [ERROR] Java not found. Install JDK 11+
    echo Download: https://adoptium.net
    pause
    exit /b 1
)

mvn -version >nul 2>&1
IF ERRORLEVEL 1 (
    echo [ERROR] Maven not found. Install Maven 3.9+
    echo Download: https://maven.apache.org/download.cgi
    pause
    exit /b 1
)

echo [OK] Java and Maven found.
echo.
echo ---------------------------------------------------
echo  Choose execution mode:
echo    1 = LambdaTest cloud (RECOMMENDED for demo)
echo    2 = Local headless Chrome
echo ---------------------------------------------------
echo.
set /p MODE="Enter 1 or 2 and press ENTER: "
echo.

IF "%MODE%"=="1" (
    echo [INFO] Running on LambdaTest cloud...
    echo [INFO] Watch live: https://automation.lambdatest.com/timeline
    echo.
    mvn clean verify
) ELSE (
    echo [INFO] Running locally with headless Chrome...
    echo.
    mvn clean verify -DLT_USERNAME=""
)

echo.
echo ===================================================
echo   Run complete!
echo ===================================================
echo.

IF EXIST "target\cucumber-reports\report.html" (
    echo [INFO] Opening HTML report...
    start target\cucumber-reports\report.html
) ELSE (
    echo [WARN] Report not found. Check build errors above.
)

echo.
echo Xray Execution: https://beyou.atlassian.net/browse/JSR-43
echo.
pause
