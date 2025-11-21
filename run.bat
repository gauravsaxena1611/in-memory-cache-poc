@echo off
REM In-Memory Cache POC - Build and Run Script for Windows
REM This script builds the Maven project and runs with appropriate JVM settings

echo ============================================================
echo In-Memory Cache POC - Spring Boot Application
echo ============================================================
echo.

REM Check if Maven is available
mvn -v >nul 2>&1
if errorlevel 1 (
    echo ERROR: Maven not found. Please install Maven 3.6.0 or later.
    echo Download from: https://maven.apache.org/download.cgi
    pause
    exit /b 1
)

echo Building project...
echo.

REM Build the project
mvn clean package -DskipTests

if errorlevel 1 (
    echo ERROR: Build failed!
    pause
    exit /b 1
)

echo.
echo ============================================================
echo Build successful!
echo ============================================================
echo.

REM Determine which JVM settings to use based on user input
echo.
echo Select run configuration:
echo 1) Development (50k records, 1GB heap) - FAST STARTUP
echo 2) Standard (5M records, 4GB heap) - FULL DEMO
echo 3) High Performance (5M records, 8GB heap) - OPTIMIZED
echo 4) Custom
echo.

set /p choice="Enter choice (1-4): "

if "%choice%"=="1" (
    echo Starting with development configuration (50k records)...
    java -Xms512m -Xmx1g ^
      -jar target/cachepoc-0.0.1-SNAPSHOT.jar ^
      --db.populate.count=50000 ^
      --db.populate.batch-size=5000
) else if "%choice%"=="2" (
    echo Starting with standard configuration (5M records)...
    java -Xms2g -Xmx4g ^
      -jar target/cachepoc-0.0.1-SNAPSHOT.jar
) else if "%choice%"=="3" (
    echo Starting with high-performance configuration (5M records)...
    java -Xms4g -Xmx8g ^
      -XX:+UseG1GC ^
      -XX:MaxGCPauseMillis=100 ^
      -jar target/cachepoc-0.0.1-SNAPSHOT.jar ^
      --db.populate.batch-size=20000
) else if "%choice%"=="4" (
    set /p heap="Enter heap size (e.g., 4g): "
    set /p count="Enter record count (default 5000000): "
    echo Starting with custom configuration...
    java -Xmx%heap% ^
      -jar target/cachepoc-0.0.1-SNAPSHOT.jar ^
      --db.populate.count=%count%
) else (
    echo Invalid choice. Exiting.
    exit /b 1
)

echo.
echo ============================================================
echo Application stopped
echo ============================================================
pause

