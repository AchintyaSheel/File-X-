@echo off
echo Setting up FileX Database...

echo This script will help you set up the MySQL database for FileX.
echo Please make sure MySQL Server is installed and running.
echo.

echo 1. Log into MySQL as root:
echo    mysql -u root -p
echo.

echo 2. Run the following SQL commands:
echo.
echo    CREATE DATABASE IF NOT EXISTS filex_db;
echo    USE filex_db;
echo.
echo    CREATE TABLE IF NOT EXISTS file_events (
echo        id INT AUTO_INCREMENT PRIMARY KEY,
echo        file_name VARCHAR(255) NOT NULL,
echo        event_type VARCHAR(50) NOT NULL,
echo        timestamp TIMESTAMP NOT NULL,
echo        sha256 VARCHAR(64),
echo        suspicious BOOLEAN DEFAULT FALSE,
echo        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
echo    );
echo.
echo    CREATE TABLE IF NOT EXISTS alerts (
echo        id INT AUTO_INCREMENT PRIMARY KEY,
echo        file_event_id INT,
echo        severity VARCHAR(20) NOT NULL,
echo        acknowledged BOOLEAN DEFAULT FALSE,
echo        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
echo        actions_taken TEXT,
echo        FOREIGN KEY (file_event_id) REFERENCES file_events(id)
echo    );
echo.

echo 3. Update the database credentials in src/main/java/com/filex/util/DatabaseConfig.java if needed:
echo.
echo    public static final String DB_URL = "jdbc:mysql://localhost:3306/filex_db";
echo    public static final String DB_USER = "root";
echo    public static final String DB_PASSWORD = "password";
echo.

echo Database setup instructions completed!