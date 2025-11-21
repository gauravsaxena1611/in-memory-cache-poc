#!/bin/bash
# In-Memory Cache POC - Build and Run Script for Linux/macOS
# This script builds the Maven project and runs with appropriate JVM settings

echo "============================================================"
echo "In-Memory Cache POC - Spring Boot Application"
echo "============================================================"
echo ""

# Check if Maven is available
if ! command -v mvn &> /dev/null; then
    echo "ERROR: Maven not found. Please install Maven 3.6.0 or later."
    echo "Download from: https://maven.apache.org/download.cgi"
    exit 1
fi

echo "Building project..."
echo ""

# Build the project
mvn clean package -DskipTests

if [ $? -ne 0 ]; then
    echo "ERROR: Build failed!"
    exit 1
fi

echo ""
echo "============================================================"
echo "Build successful!"
echo "============================================================"
echo ""

# Determine which JVM settings to use based on user input
echo ""
echo "Select run configuration:"
echo "1) Development (50k records, 1GB heap) - FAST STARTUP"
echo "2) Standard (5M records, 4GB heap) - FULL DEMO"
echo "3) High Performance (5M records, 8GB heap) - OPTIMIZED"
echo "4) Custom"
echo ""

read -p "Enter choice (1-4): " choice

case $choice in
    1)
        echo "Starting with development configuration (50k records)..."
        java -Xms512m -Xmx1g \
          -jar target/cachepoc-0.0.1-SNAPSHOT.jar \
          --db.populate.count=50000 \
          --db.populate.batch-size=5000
        ;;
    2)
        echo "Starting with standard configuration (5M records)..."
        java -Xms2g -Xmx4g \
          -jar target/cachepoc-0.0.1-SNAPSHOT.jar
        ;;
    3)
        echo "Starting with high-performance configuration (5M records)..."
        java -Xms4g -Xmx8g \
          -XX:+UseG1GC \
          -XX:MaxGCPauseMillis=100 \
          -jar target/cachepoc-0.0.1-SNAPSHOT.jar \
          --db.populate.batch-size=20000
        ;;
    4)
        read -p "Enter heap size (e.g., 4g): " heap
        read -p "Enter record count (default 5000000): " count
        echo "Starting with custom configuration..."
        java -Xmx${heap} \
          -jar target/cachepoc-0.0.1-SNAPSHOT.jar \
          --db.populate.count=${count}
        ;;
    *)
        echo "Invalid choice. Exiting."
        exit 1
        ;;
esac

echo ""
echo "============================================================"
echo "Application stopped"
echo "============================================================"

