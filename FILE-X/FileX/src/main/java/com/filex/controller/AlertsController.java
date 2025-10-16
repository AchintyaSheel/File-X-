package com.filex.controller;

import com.filex.model.FileEvent;
import com.filex.model.Alert;
import com.filex.service.DatabaseService;
import com.filex.theme.Colors;
import com.filex.util.AnimationUtil;
import com.filex.util.FXUtil;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;

import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;
import java.util.ArrayList;
import java.util.List;

/**
 * Controller class for the Alerts view.
 * Manages the display and interaction with security alerts.
 * 
 * Future integration points:
 * - AlertService: Will provide real-time alerts
 * - NotificationService: Will handle alert notifications
 */
public class AlertsController implements Initializable {

    @FXML
    private VBox alertsContainer;
    
    @FXML
    private ListView<String> alertsList;
    
    @FXML
    private Label lblAlertCount;
    
    @FXML
    private Button btnClearAlerts;
    
    @FXML
    private Button btnRefreshAlerts;
    
    @FXML
    private TextField txtSearchAlerts;
    
    @FXML
    private ComboBox<String> cmbSeverityFilter;
    
    @FXML
    private CheckBox chkUnacknowledgedOnly;
    
    @FXML
    private VBox notificationCenter;
    
    private ObservableList<String> masterAlerts;
    private FilteredList<String> filteredAlerts;
    private DatabaseService databaseService;
    private List<Alert> alertObjects;
    
    private DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss");
    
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
        
        alertObjects = new ArrayList<>();
        
        // Set up UI components
        setupUI();
        
        // Load mock alerts
        loadAlerts();
        
        // Set up button actions
        setupButtonActions();
    }
    
    /**
     * Set up UI components
     */
    private void setupUI() {
        // Set up severity filter combo box
        cmbSeverityFilter.getItems().addAll("All", "LOW", "MEDIUM", "HIGH", "CRITICAL");
        cmbSeverityFilter.setValue("All");
        
        // Add listeners for filters
        txtSearchAlerts.textProperty().addListener((observable, oldValue, newValue) -> filterAlerts());
        cmbSeverityFilter.valueProperty().addListener((observable, oldValue, newValue) -> filterAlerts());
        chkUnacknowledgedOnly.selectedProperty().addListener((observable, oldValue, newValue) -> filterAlerts());
    }
    
    /**
     * Set up button actions
     */
    private void setupButtonActions() {
        btnClearAlerts.setOnAction(event -> clearAlerts());
        btnRefreshAlerts.setOnAction(event -> refreshAlerts());
    }
    
    /**
     * Load alerts from the database
     */
    private void loadAlerts() {
        masterAlerts = FXCollections.observableArrayList();
        alertObjects.clear();
        
        try {
            // Initialize database service
            databaseService.initialize();
            
            // First, get suspicious events from database
            List<FileEvent> fileEvents = databaseService.getSuspiciousEvents();
            for (FileEvent event : fileEvents) {
                String alertMessage = "SUSPICIOUS: " + event.getFileName() + " was " + event.getEventType() + 
                                    " at " + event.getTimestamp().format(timeFormatter);
                masterAlerts.add(alertMessage);
                
                // Create alert object
                Alert alert = new Alert();
                alert.setId(alertObjects.size() + 1);
                alert.setSeverity("HIGH");
                alert.setCreatedAt(event.getTimestamp());
                alert.setAcknowledged(false);
                alertObjects.add(alert);
            }
            
            // Also get alerts from the alerts table
            List<Alert> alerts = databaseService.getAllAlerts();
            for (Alert alert : alerts) {
                // Find the corresponding file event for this alert
                // For now, we'll just create a generic alert message
                String alertMessage = "ALERT [" + alert.getSeverity() + "]: Suspicious activity detected at " + 
                                    alert.getCreatedAt().format(timeFormatter);
                masterAlerts.add(alertMessage);
                alertObjects.add(alert);
            }
            
        } catch (Exception e) {
            System.err.println("Error loading alerts from database: " + e.getMessage());
            e.printStackTrace();
        }
        
        // Add some additional mock alerts if no real alerts found
        if (masterAlerts.isEmpty()) {
            masterAlerts.addAll(
                "WARNING: database_backup.sql was modified at " + LocalDateTime.now().minusMinutes(15).format(timeFormatter),
                "SUSPICIOUS: api_keys.json was accessed at " + LocalDateTime.now().minusMinutes(30).format(timeFormatter),
                "CRITICAL: confidential_report.pdf was copied to external device at " + LocalDateTime.now().minusMinutes(45).format(timeFormatter)
            );
        }
        
        // Update alert count
        lblAlertCount.setText(String.valueOf(masterAlerts.size()));
        
        // Set up filtered list
        filteredAlerts = new FilteredList<>(masterAlerts, p -> true);
        alertsList.setItems(filteredAlerts);
    }
    
    /**
     * Filter alerts based on criteria
     */
    private void filterAlerts() {
        filteredAlerts.setPredicate(alert -> {
            // Search text filter
            String searchText = txtSearchAlerts.getText().toLowerCase();
            if (!searchText.isEmpty() && !alert.toLowerCase().contains(searchText)) {
                return false;
            }
            
            // Severity filter
            String severity = cmbSeverityFilter.getValue();
            if (!"All".equals(severity)) {
                if (!alert.toUpperCase().contains(severity)) {
                    return false;
                }
            }
            
            // Unacknowledged only filter
            if (chkUnacknowledgedOnly.isSelected()) {
                // In a real implementation, we would check the alert's acknowledged status
                // For now, we'll just filter based on the presence of "SUSPICIOUS" or "CRITICAL"
                if (!alert.contains("SUSPICIOUS") && !alert.contains("CRITICAL")) {
                    return false;
                }
            }
            
            return true;
        });
    }
    
    /**
     * Add a new alert to the list
     * 
     * @param alert The alert message to add
     */
    public void addAlert(String alert) {
        // Add to the top of the list
        masterAlerts.add(0, alert);
        
        // Update alert count
        lblAlertCount.setText(String.valueOf(masterAlerts.size()));
        
        // Apply animation
        AnimationUtil.fadeInNode(alertsList, 0.5);
        
        // Show notification
        showNotification(alert);
    }
    
    /**
     * Add an alert object to the list
     * 
     * @param alert The alert object to add
     */
    public void addAlertObject(Alert alert) {
        // Create alert message
        String alertMessage = "ALERT [" + alert.getSeverity() + "]: Suspicious activity detected at " + 
                            alert.getCreatedAt().format(timeFormatter);
        
        // Add to the top of the list
        masterAlerts.add(0, alertMessage);
        
        // Add to alert objects list
        alertObjects.add(alert);
        
        // Update alert count
        lblAlertCount.setText(String.valueOf(masterAlerts.size()));
        
        // Apply animation
        AnimationUtil.fadeInNode(alertsList, 0.5);
        
        // Show notification
        showNotification(alertMessage);
    }
    
    /**
     * Add a file event as an alert
     * 
     * @param event The file event to add as an alert
     */
    public void addFileEventAlert(FileEvent event) {
        String alertMessage = (event.isSuspicious() ? "SUSPICIOUS: " : "INFO: ") + 
                             event.getFileName() + " was " + event.getEventType() + 
                             " at " + event.getTimestamp().format(timeFormatter);
        addAlert(alertMessage);
        
        // Create alert object
        Alert alertObj = new Alert();
        alertObj.setId(alertObjects.size() + 1);
        alertObj.setSeverity(event.isSuspicious() ? "HIGH" : "LOW");
        alertObj.setCreatedAt(event.getTimestamp());
        alertObj.setAcknowledged(false);
        alertObjects.add(alertObj);
    }
    
    /**
     * Show a notification for a new alert
     * 
     * @param message The alert message
     */
    private void showNotification(String message) {
        // In a real implementation, this would show a system notification
        // For now, we'll just show an alert dialog
        FXUtil.showAlert("New Alert", message);
    }
    
    /**
     * Clear all alerts from the list
     */
    @FXML
    private void clearAlerts() {
        masterAlerts.clear();
        lblAlertCount.setText("0");
        FXUtil.showAlert("Alerts Cleared", "All alerts have been cleared.");
    }
    
    /**
     * Refresh alerts from the database
     */
    @FXML
    private void refreshAlerts() {
        loadAlerts();
        FXUtil.showAlert("Alerts Refreshed", "Alert data has been refreshed.");
    }
    
    /**
     * Acknowledge selected alert
     */
    @FXML
    private void acknowledgeAlert() {
        // In a real implementation, this would mark the selected alert as acknowledged
        FXUtil.showAlert("Alert Acknowledged", "Selected alert has been acknowledged.");
    }
    
    /**
     * Show notification center
     */
    @FXML
    private void showNotificationCenter() {
        // Create a dialog for the notification center
        javafx.scene.control.Dialog<Void> dialog = new javafx.scene.control.Dialog<>();
        dialog.setTitle("Notification Center");
        dialog.setHeaderText("Recent Notifications");
        dialog.setResizable(true);
        
        // Create content
        VBox content = new VBox(10);
        content.setPadding(new javafx.geometry.Insets(20));
        
        // Add a scroll pane for notifications
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setPrefHeight(400);
        scrollPane.setFitToWidth(true);
        
        // Create notification list
        VBox notificationList = new VBox(10);
        
        // Add notifications from alerts
        for (String alert : masterAlerts) {
            // Create notification item
            HBox item = new HBox(10);
            item.setStyle("-fx-background-color: -card-bg; -fx-padding: 15; -fx-background-radius: 8; -fx-border-color: #E2E8F0; -fx-border-width: 1; -fx-border-radius: 8;");
            
            // Add time
            Label timeLabel = new Label(LocalDateTime.now().format(timeFormatter));
            timeLabel.setStyle("-fx-text-fill: -text-secondary; -fx-font-size: 12px;");
            
            // Add notification text
            Label textLabel = new Label(alert);
            textLabel.setStyle("-fx-text-fill: -text-primary; -fx-font-size: 14px;");
            
            item.getChildren().addAll(timeLabel, textLabel);
            notificationList.getChildren().add(item);
        }
        
        scrollPane.setContent(notificationList);
        content.getChildren().add(scrollPane);
        
        // Add action buttons
        HBox buttonBox = new HBox(10);
        buttonBox.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);
        
        Button clearButton = new Button("Clear All");
        clearButton.setOnAction(e -> {
            notificationList.getChildren().clear();
            FXUtil.showAlert("Notifications", "All notifications cleared.");
        });
        
        Button closeButton = new Button("Close");
        closeButton.setOnAction(e -> dialog.close());
        
        buttonBox.getChildren().addAll(clearButton, closeButton);
        content.getChildren().add(buttonBox);
        
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().add(javafx.scene.control.ButtonType.CLOSE);
        
        // Show dialog
        dialog.showAndWait();
    }
}