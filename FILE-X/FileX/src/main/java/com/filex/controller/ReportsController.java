package com.filex.controller;

import com.filex.model.FileEvent;
import com.filex.service.DatabaseService;
import com.filex.util.FXUtil;
import com.filex.util.AnimationUtil;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

/**
 * Controller class for the Reports view.
 * Manages the generation and display of security reports.
 * 
 * Future integration points:
 * - ReportService: Will generate actual reports
 * - DatabaseService: Will provide historical data
 * - ExportService: Will handle report export functionality
 */
public class ReportsController implements Initializable {

    @FXML
    private VBox reportsContainer;
    
    @FXML
    private Button btnRefresh;
    
    @FXML
    private Button btnGenerate;
    
    @FXML
    private Button btnExportReport;
    
    @FXML
    private DatePicker dateFrom;
    
    @FXML
    private DatePicker dateTo;
    
    @FXML
    private ComboBox<String> cmbReportType;
    
    @FXML
    private Label lblTotalEvents;
    
    @FXML
    private Label lblSuspiciousEvents;
    
    @FXML
    private Label lblFilesAccessed;
    
    @FXML
    private BarChart<String, Number> barChartEvents;
    
    @FXML
    private PieChart pieChartSeverity;
    
    @FXML
    private TableView<ReportItem> tableReport;
    
    @FXML
    private TableColumn<ReportItem, String> colReportDate;
    
    @FXML
    private TableColumn<ReportItem, String> colReportEvent;
    
    @FXML
    private TableColumn<ReportItem, String> colReportFile;
    
    @FXML
    private TableColumn<ReportItem, String> colReportSeverity;
    
    @FXML
    private TableColumn<ReportItem, String> colReportDetails;
    
    @FXML
    private Label lblReportStatus;
    
    private DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    // Database service instance
    private DatabaseService databaseService = DatabaseService.getInstance();
    
    /**
     * Initialize the controller
     * 
     * @param location The location used to resolve relative paths for the root object
     * @param resources The resources used to localize the root object
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Initialize database service
        databaseService.initialize();
        
        // Set up the report components
        setupReportComponents();
        
        // Load initial data
        loadInitialData();
        
        // Set up button actions
        setupButtonActions();
        
        // Apply initial animation
        AnimationUtil.fadeInNode(reportsContainer, 0.5);
    }
    
    /**
     * Set up the report components
     */
    private void setupReportComponents() {
        // Initialize database service
        databaseService.initialize();
        
        // Set up report type combo box
        cmbReportType.getItems().addAll("Daily Summary", "Weekly Report", "Monthly Analysis", "Custom Range");
        cmbReportType.setValue("Daily Summary");
        
        // Set up table columns
        colReportDate.setCellValueFactory(new PropertyValueFactory<>("date"));
        colReportEvent.setCellValueFactory(new PropertyValueFactory<>("event"));
        colReportFile.setCellValueFactory(new PropertyValueFactory<>("file"));
        colReportSeverity.setCellValueFactory(new PropertyValueFactory<>("severity"));
        colReportDetails.setCellValueFactory(new PropertyValueFactory<>("details"));
        
        // Set up date pickers with default values
        LocalDate today = LocalDate.now();
        dateTo.setValue(today);
        dateFrom.setValue(today.minusDays(7)); // Default to last 7 days
        
        // Set up chart titles
        barChartEvents.setTitle("Events by Type");
        pieChartSeverity.setTitle("Events by Severity");
    }
    
    /**
     * Load initial data for the reports
     */
    private void loadInitialData() {
        // Generate real report data
        generateReportData();
    }
    
    /**
     * Generate report data
     */
    private void generateReportData() {
        try {
            // Ensure database is initialized
            databaseService.initialize();
            
            // Get events from database within the selected date range
            List<FileEvent> allEvents = getEventsWithinDateRange();
            
            // Update UI on the JavaFX application thread
            javafx.application.Platform.runLater(() -> {
                // Update summary cards with real data
                lblTotalEvents.setText(String.valueOf(allEvents.size()));
                
                long suspiciousCount = allEvents.stream()
                        .filter(FileEvent::isSuspicious)
                        .count();
                lblSuspiciousEvents.setText(String.valueOf(suspiciousCount));
                
                long filesAccessed = allEvents.stream()
                        .map(FileEvent::getFileName)
                        .distinct()
                        .count();
                lblFilesAccessed.setText(String.valueOf(filesAccessed));
                
                // Update bar chart with real data
                updateBarChart(allEvents);
                
                // Update pie chart with real data
                updatePieChart(allEvents);
                
                // Update table with real data
                updateReportTable(allEvents);
                
                // Update status
                lblReportStatus.setText("Report generated for " + dateFrom.getValue() + " to " + dateTo.getValue());
            });
        } catch (Exception e) {
            System.err.println("Error generating report data: " + e.getMessage());
            e.printStackTrace();
            
            // Show error in UI
            javafx.application.Platform.runLater(() -> {
                lblTotalEvents.setText("Error");
                lblSuspiciousEvents.setText("Error");
                lblFilesAccessed.setText("Error");
                lblReportStatus.setText("Error generating report: " + e.getMessage());
            });
        }
    }
    
    /**
     * Get events within the selected date range
     * 
     * @return List of FileEvent objects within the date range
     */
    private List<FileEvent> getEventsWithinDateRange() {
        try {
            // Ensure database is initialized
            databaseService.initialize();
            
            // Check if both dates are selected
            if (dateFrom.getValue() != null && dateTo.getValue() != null) {
                LocalDateTime startDate = dateFrom.getValue().atStartOfDay();
                LocalDateTime endDate = dateTo.getValue().atTime(23, 59, 59);
                
                System.out.println("ReportsController: Fetching events between " + startDate + " and " + endDate);
                
                // Use the new method to get events within date range
                List<FileEvent> events = databaseService.getEventsByDateRange(startDate, endDate);
                System.out.println("ReportsController: Found " + events.size() + " events in date range");
                return events;
            } else {
                System.out.println("ReportsController: Date range not fully selected, fetching all events");
            }
            
            // If no date range is selected, return all events
            System.out.println("ReportsController: Fetching all events from database");
            List<FileEvent> events = databaseService.getAllEvents();
            System.out.println("ReportsController: Found " + events.size() + " events in total");
            return events;
        } catch (Exception e) {
            System.err.println("ReportsController: Error in getEventsWithinDateRange: " + e.getMessage());
            e.printStackTrace();
            return new ArrayList<>(); // Return empty list on error
        }
    }
    
    /**
     * Update the bar chart with real data
     */
    private void updateBarChart(List<FileEvent> events) {
        System.out.println("Updating bar chart with " + events.size() + " events");
        javafx.application.Platform.runLater(() -> {
            barChartEvents.getData().clear();
            
            // Count events by type
            Map<String, Long> eventTypeCounts = events.stream()
                    .collect(Collectors.groupingBy(FileEvent::getEventType, Collectors.counting()));
            
            System.out.println("Event type counts: " + eventTypeCounts);
            
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Event Types");
            
            // Add data for each event type
            eventTypeCounts.forEach((eventType, count) -> 
                series.getData().add(new XYChart.Data<>(eventType, count)));
            
            barChartEvents.getData().add(series);
        });
    }
    
    /**
     * Update the pie chart with real data
     */
    private void updatePieChart(List<FileEvent> events) {
        System.out.println("Updating pie chart with " + events.size() + " events");
        javafx.application.Platform.runLater(() -> {
            pieChartSeverity.getData().clear();
            
            // Count events by severity (suspicious vs normal)
            long suspiciousCount = events.stream()
                    .filter(FileEvent::isSuspicious)
                    .count();
            
            long normalCount = events.size() - suspiciousCount;
            
            System.out.println("Normal events: " + normalCount + ", Suspicious events: " + suspiciousCount);
            
            // Add data to pie chart
            if (normalCount > 0) {
                pieChartSeverity.getData().add(new PieChart.Data("Normal", normalCount));
            }
            
            if (suspiciousCount > 0) {
                pieChartSeverity.getData().add(new PieChart.Data("Suspicious", suspiciousCount));
            }
        });
    }
    
    /**
     * Update the report table with real data
     */
    private void updateReportTable(List<FileEvent> events) {
        System.out.println("Updating report table with " + events.size() + " events");
        javafx.application.Platform.runLater(() -> {
            tableReport.getItems().clear();
            
            // Convert FileEvent objects to ReportItem objects
            List<ReportItem> reportItems = events.stream()
                    .map(event -> new ReportItem(
                            event.getTimestamp().format(dateTimeFormatter),
                            event.getEventType(),
                            event.getFileName(),
                            event.isSuspicious() ? "Suspicious" : "Normal",
                            "Event recorded at " + event.getTimestamp().format(dateTimeFormatter)))
                    .collect(Collectors.toList());
            
            tableReport.getItems().addAll(reportItems);
        });
    }
    
    /**
     * Set up button actions
     */
    private void setupButtonActions() {
        btnRefresh.setOnAction(event -> {
            refreshReport();
            AnimationUtil.pulseNode(btnRefresh, 1, 0.3);
        });
        
        btnGenerate.setOnAction(event -> {
            generateReport();
            AnimationUtil.pulseNode(btnGenerate, 1, 0.3);
        });
        
        btnExportReport.setOnAction(event -> {
            exportReport();
            AnimationUtil.pulseNode(btnExportReport, 1, 0.3);
        });
    }
    
    /**
     * Refresh the report data
     */
    private void refreshReport() {
        generateReportData();
        FXUtil.showAlert("Refresh", "Report data has been refreshed.");
    }
    
    /**
     * Generate a new report based on the selected criteria
     */
    private void generateReport() {
        // Validate date range
        if (dateFrom.getValue() == null || dateTo.getValue() == null) {
            FXUtil.showAlert("Invalid Date Range", "Please select both start and end dates.");
            return;
        }
        
        if (dateFrom.getValue().isAfter(dateTo.getValue())) {
            FXUtil.showAlert("Invalid Date Range", "Start date must be before end date.");
            return;
        }
        
        // Generate report
        generateReportData();
        FXUtil.showAlert("Report Generated", "Report has been generated for the selected date range.");
    }
    
    /**
     * Export the current report
     */
    private void exportReport() {
        // TODO: Implement actual report export functionality
        FXUtil.showAlert("Export Report", "This feature will export the report to PDF/CSV in the future.");
    }
    
    /**
     * Inner class to represent a report item
     */
    public static class ReportItem {
        private final String date;
        private final String event;
        private final String file;
        private final String severity;
        private final String details;
        
        public ReportItem(String date, String event, String file, String severity, String details) {
            this.date = date;
            this.event = event;
            this.file = file;
            this.severity = severity;
            this.details = details;
        }
        
        public String getDate() { return date; }
        public String getEvent() { return event; }
        public String getFile() { return file; }
        public String getSeverity() { return severity; }
        public String getDetails() { return details; }
    }
}