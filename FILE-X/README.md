# FileX Backend Implementation

This document describes the backend implementation for the FileX application.

## Prerequisites

1. Java JDK 21
2. JavaFX 21 SDK

## Database Setup

The application uses SQLite as its database, which is automatically created when the application runs. No separate database installation is required.

## Building and Running

1. Build the project:
   ```bash
   .\compile.bat
   ```

2. Run the application:
   ```bash
   .\run.bat
   ```

3. Test the backend components:
   ```bash
   .\test-backend.bat
   ```

4. Run integration tests:
   ```bash
   .\test-integration.bat
   ```

## Backend Components

### DatabaseService
- Handles all database operations
- Uses SQLite for persistent storage
- Manages tables for file events and alerts
- Automatic database file creation

### MonitorService
- Implements real-time file system monitoring using Java's WatchService API
- Detects file creation, modification, and deletion events
- Stores events in the database
- Computes SHA-256 hashes for files

### AlertService
- Analyzes file events for suspicious activities
- Generates alerts for potential security threats
- Implements detection for:
  - Bulk copy operations
  - Frequent file modifications
  - Off-hours activity

### HashUtil
- Computes SHA-256 hashes for files
- Handles file I/O and cryptographic operations
- Returns empty string for non-existent files

## Dependencies

The project uses the following dependencies:
- SQLite JDBC Driver 3.42.0.0
- JavaFX 21
- Gson 2.10.1 (for JSON processing)

These dependencies are managed through Gradle and will be automatically downloaded when building the project, or downloaded automatically by the run scripts.

## Integration Flow

1. User selects a folder through the UI
2. The folder path is stored in preferences
3. User clicks "Start Monitoring"
4. MonitorService begins watching the selected folder
5. File events are detected in real-time
6. SHA-256 hashes are computed for files
7. Events are stored in the SQLite database
8. UI refreshes to show new events
9. User can stop monitoring at any time