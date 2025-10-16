package com.filex.service;

import com.filex.model.Alert;
import com.filex.model.FileEvent;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service class for handling alert detection and generation.
 * This service analyzes file events to detect suspicious activities.
 */
public class AlertService {
    
    private DatabaseService databaseService;
    
    /**
     * Constructor
     */
    public AlertService() {
        // Use the singleton instance
        this.databaseService = DatabaseService.getInstance();
        this.databaseService.initialize();
    }
    
    /**
     * Analyze file events and generate alerts for suspicious activities.
     * 
     * @param events List of file events to analyze
     */
    public void analyzeEvents(List<FileEvent> events) {
        // Check for bulk copy operations
        checkBulkCopyOperations(events);
        
        // Check for frequent modifications to the same file
        checkFrequentModifications(events);
        
        // Check for off-hours activity
        checkOffHoursActivity(events);
    }
    
    /**
     * Check for bulk copy operations that might indicate data exfiltration.
     * 
     * @param events List of file events to analyze
     */
    private void checkBulkCopyOperations(List<FileEvent> events) {
        // Simple implementation - in a real system, this would be more sophisticated
        // and would track events in real-time within a specific time window
        
        long copyCount = events.stream()
            .filter(event -> "CREATE".equals(event.getEventType()))
            .count();
            
        // If more than 10 files were created in a short period, generate an alert
        if (copyCount > 10) {
            Alert alert = new Alert();
            alert.setFileEventId(0); // Would be set to a specific event ID in real implementation
            alert.setSeverity("HIGH");
            alert.setAcknowledged(false);
            alert.setCreatedAt(LocalDateTime.now());
            alert.setActionsTaken("Bulk file creation detected");
            
            databaseService.saveAlert(alert);
            System.out.println("ALERT: Bulk copy operation detected - " + copyCount + " files created");
        }
    }
    
    /**
     * Check for frequent modifications to the same file.
     * 
     * @param events List of file events to analyze
     */
    private void checkFrequentModifications(List<FileEvent> events) {
        // Simple implementation - in a real system, this would track modifications
        // to specific files over time
        
        // This is a placeholder for the actual implementation
        System.out.println("Checking for frequent modifications...");
    }
    
    /**
     * Check for file activity during off-hours.
     * 
     * @param events List of file events to analyze
     */
    private void checkOffHoursActivity(List<FileEvent> events) {
        // Simple implementation - in a real system, this would check actual timestamps
        // against configured off-hours
        
        // This is a placeholder for the actual implementation
        System.out.println("Checking for off-hours activity...");
    }
    
    /**
     * Generate an alert for a suspicious file event.
     * 
     * @param event The suspicious file event
     * @param severity The severity level (LOW, MEDIUM, HIGH, CRITICAL)
     * @param reason The reason for the alert
     */
    public void generateAlert(FileEvent event, String severity, String reason) {
        Alert alert = new Alert();
        alert.setFileEventId(0); // Would be set to a specific event ID in real implementation
        alert.setSeverity(severity);
        alert.setAcknowledged(false);
        alert.setCreatedAt(LocalDateTime.now());
        alert.setActionsTaken(reason);
        
        databaseService.saveAlert(alert);
        System.out.println("ALERT Generated: " + severity + " - " + reason);
    }
    
    /**
     * Close resources.
     */
    public void close() {
        databaseService.close();
    }
}