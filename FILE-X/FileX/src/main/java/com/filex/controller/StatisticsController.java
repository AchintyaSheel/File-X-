package com.filex.controller;

import com.filex.model.FileEvent;
import com.filex.service.DatabaseService;
import com.filex.util.AnimationUtil;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;
import java.util.Map;
import java.util.HashMap;

/**
 * Controller class for the Statistics view.
 * Manages the display of statistical data and analytics.
 */
public class StatisticsController implements Initializable {

    @FXML
    private VBox statisticsContainer;
    
    @FXML
    private Label lblTotalEvents;
    
    @FXML
    private Label lblSuspiciousEvents;
    
    @FXML
    private Label lblFilesMonitored;
    
    @FXML
    private Label lblAlertsGenerated;
    
    @FXML
    private LineChart<String, Number> lineChartEvents;
    
    @FXML
    private PieChart pieChartTypes;
    
    @FXML
    private BarChart<String, Number> barChartSeverity;
    
    @FXML
    private Button btnRefresh;
    
    private DatabaseService databaseService;
    
    /**
     * Initialize the controller
     * 
     * @param location The location used to resolve relative paths for the root object
     * @param resources The resources used to localize the root object
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Initialize database service using singleton pattern
        databaseService = DatabaseService.getInstance();
        
        // Set up button actions
        setupButtonActions();
        
        // Load data
        loadData();
        
        // Apply initial animation
        AnimationUtil.fadeInNode(statisticsContainer, 0.5);
    }
    
    /**
     * Set up button actions
     */
    private void setupButtonActions() {
        btnRefresh.setOnAction(event -> {
            loadData();
            AnimationUtil.pulseNode(btnRefresh, 1, 0.3);
        });
    }
    
    /**
     * Load data from the database and update UI
     */
    private void loadData() {
        try {
            databaseService.initialize();
            // Get file events from database
            List<FileEvent> events = databaseService.getAllEvents();
            
            // Update summary cards
            updateSummaryCards(events);
            
            // Update charts
            updateCharts(events);
        } catch (Exception e) {
            System.err.println("Error loading data from database: " + e.getMessage());
            e.printStackTrace();
            
            // Show error in UI
            lblTotalEvents.setText("Error");
            lblSuspiciousEvents.setText("Error");
            lblFilesMonitored.setText("Error");
            lblAlertsGenerated.setText("Error");
        }
    }
    
    /**
     * Update summary cards with data
     * 
     * @param events List of file events
     */
    private void updateSummaryCards(List<FileEvent> events) {
        // Total events
        lblTotalEvents.setText(String.valueOf(events.size()));
        
        // Suspicious events
        long suspiciousCount = events.stream()
                .filter(FileEvent::isSuspicious)
                .count();
        lblSuspiciousEvents.setText(String.valueOf(suspiciousCount));
        
        // Files monitored (unique file names)
        long filesMonitored = events.stream()
                .map(FileEvent::getFileName)
                .distinct()
                .count();
        lblFilesMonitored.setText(String.valueOf(filesMonitored));
        
        // Alerts generated (same as suspicious events for now)
        lblAlertsGenerated.setText(String.valueOf(suspiciousCount));
    }
    
    /**
     * Update charts with data
     * 
     * @param events List of file events
     */
    private void updateCharts(List<FileEvent> events) {
        // Update line chart (events over time)
        updateLineChart(events);
        
        // Update pie chart (event type distribution)
        updatePieChart(events);
        
        // Update bar chart (severity distribution)
        updateBarChart(events);
    }
    
    /**
     * Update line chart with events over time data
     * 
     * @param events List of file events
     */
    private void updateLineChart(List<FileEvent> events) {
        // Clear existing data
        lineChartEvents.getData().clear();
        
        // Create series
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Events");
        
        // Group events by hour (simplified for demo)
        Map<String, Integer> hourlyEvents = new HashMap<>();
        for (FileEvent event : events) {
            String hour = event.getTimestamp().getHour() + ":00";
            hourlyEvents.put(hour, hourlyEvents.getOrDefault(hour, 0) + 1);
        }
        
        // Add data to series
        for (Map.Entry<String, Integer> entry : hourlyEvents.entrySet()) {
            series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }
        
        // Add series to chart
        lineChartEvents.getData().add(series);
    }
    
    /**
     * Update pie chart with event type distribution
     * 
     * @param events List of file events
     */
    private void updatePieChart(List<FileEvent> events) {
        // Clear existing data
        pieChartTypes.getData().clear();
        
        // Group events by type
        Map<String, Integer> typeCounts = new HashMap<>();
        for (FileEvent event : events) {
            String type = event.getEventType();
            typeCounts.put(type, typeCounts.getOrDefault(type, 0) + 1);
        }
        
        // Add data to chart
        for (Map.Entry<String, Integer> entry : typeCounts.entrySet()) {
            PieChart.Data data = new PieChart.Data(entry.getKey(), entry.getValue());
            pieChartTypes.getData().add(data);
        }
    }
    
    /**
     * Update bar chart with severity distribution
     * 
     * @param events List of file events
     */
    private void updateBarChart(List<FileEvent> events) {
        // Clear existing data
        barChartSeverity.getData().clear();
        
        // Group events by severity
        Map<String, Integer> severityCounts = new HashMap<>();
        for (FileEvent event : events) {
            String severity = event.isSuspicious() ? "Suspicious" : "Normal";
            severityCounts.put(severity, severityCounts.getOrDefault(severity, 0) + 1);
        }
        
        // Create series
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Severity");
        
        // Add data to series
        for (Map.Entry<String, Integer> entry : severityCounts.entrySet()) {
            series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }
        
        // Add series to chart
        barChartSeverity.getData().add(series);
    }
}