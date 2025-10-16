package com.filex.controller;

import com.filex.model.FileEvent;
import com.filex.service.DatabaseService;
import com.filex.service.MonitorService;
import com.filex.util.FXUtil;
import com.filex.util.AnimationUtil;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.scene.control.CheckBox;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.stage.FileChooser;
import javafx.application.Platform;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;
import java.util.function.Predicate;

/**
 * Controller class for the Logs view.
 * Manages the display of file events in a detailed table format.
 * 
 * Future integration points:
 * - DatabaseService: Will provide historical file events
 * - ExportService: Will handle CSV export functionality
 */
public class LogsController implements Initializable {

    @FXML
    private VBox logsContainer;
    
    @FXML
    private TableView<FileEvent> tableLogs;
    
    @FXML
    private TableColumn<FileEvent, String> colFileName;
    
    @FXML
    private TableColumn<FileEvent, String> colEventType;
    
    @FXML
    private TableColumn<FileEvent, String> colTimestamp;
    
    @FXML
    private TableColumn<FileEvent, String> colHash;
    
    @FXML
    private TableColumn<FileEvent, String> colStatus;
    
    @FXML
    private Button btnExportCSV;
    
    @FXML
    private Button btnRefresh;
    
    @FXML
    private TextField txtSearch;
    
    @FXML
    private ComboBox<String> cmbEventType;
    
    @FXML
    private ComboBox<String> cmbSeverity;
    
    @FXML
    private CheckBox chkSuspiciousOnly;
    
    private ObservableList<FileEvent> masterData;
    private FilteredList<FileEvent> filteredData;
    private DatabaseService databaseService;
    private MonitorService monitorService;
    
    private DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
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
        
        // Initialize monitor service for real-time updates
        monitorService = new MonitorService();
        monitorService.setOnFileEventListener(this::onFileEvent);
        
        // Set up the table columns
        setupTableColumns();
        
        // Set up filters
        setupFilters();
        
        // Load data from database
        loadData();
        
        // Set up button actions
        setupButtonActions();
        
        // Apply initial animation
        AnimationUtil.fadeInNode(logsContainer, 0.5);
    }
    
    /**
     * Handle real-time file events for immediate UI updates
     * 
     * @param event The file event that occurred
     */
    private void onFileEvent(FileEvent event) {
        // Add the new event to the beginning of the list for immediate display
        Platform.runLater(() -> {
            masterData.add(0, event);
            filterData(); // Re-apply filters to ensure consistency
        });
    }
    
    /**
     * Set up the table columns
     */
    private void setupTableColumns() {
        colFileName.setCellValueFactory(new PropertyValueFactory<>("fileName"));
        colEventType.setCellValueFactory(new PropertyValueFactory<>("eventType"));
        colTimestamp.setCellValueFactory(cellData -> {
            LocalDateTime timestamp = cellData.getValue().getTimestamp();
            return new javafx.beans.property.SimpleStringProperty(timestamp.format(timeFormatter));
        });
        colHash.setCellValueFactory(new PropertyValueFactory<>("sha256"));
        colStatus.setCellValueFactory(cellData -> {
            boolean suspicious = cellData.getValue().isSuspicious();
            return new javafx.beans.property.SimpleStringProperty(suspicious ? "Suspicious" : "Normal");
        });
        
        // Set up row factory for styling suspicious rows
        tableLogs.setRowFactory(tv -> {
            javafx.scene.control.TableRow<FileEvent> row = new javafx.scene.control.TableRow<FileEvent>() {
                @Override
                protected void updateItem(FileEvent event, boolean empty) {
                    super.updateItem(event, empty);
                    if (event == null || empty) {
                        setStyle("");
                        getStyleClass().remove("suspicious-row");
                    } else if (event.isSuspicious()) {
                        // Style suspicious rows with red left border
                        getStyleClass().add("suspicious-row");
                    } else {
                        getStyleClass().remove("suspicious-row");
                    }
                }
            };
            
            // Add hover effect
            row.setOnMouseEntered(event -> {
                if (!row.isEmpty()) {
                    row.setStyle("-fx-background-color: rgba(0,120,212,0.08);");
                }
            });
            
            row.setOnMouseExited(event -> {
                FileEvent fileEvent = row.getItem();
                if (fileEvent != null && fileEvent.isSuspicious()) {
                    row.getStyleClass().add("suspicious-row");
                } else {
                    row.setStyle("");
                }
            });
            
            // Add click animation
            row.setOnMouseClicked(event -> {
                if (!row.isEmpty()) {
                    AnimationUtil.pulseNode(row, 1, 0.2);
                }
            });
            
            return row;
        });
    }
    
    /**
     * Set up filters for the table
     */
    private void setupFilters() {
        // Set up event type combo box
        cmbEventType.getItems().addAll("All", "Created", "Modified", "Deleted", "Renamed", "Copied");
        cmbEventType.setValue("All");
        
        // Set up severity combo box
        cmbSeverity.getItems().addAll("All", "Normal", "Suspicious");
        cmbSeverity.setValue("All");
        
        // Add listeners for filters
        txtSearch.textProperty().addListener((observable, oldValue, newValue) -> filterData());
        cmbEventType.valueProperty().addListener((observable, oldValue, newValue) -> filterData());
        cmbSeverity.valueProperty().addListener((observable, oldValue, newValue) -> filterData());
        chkSuspiciousOnly.selectedProperty().addListener((observable, oldValue, newValue) -> filterData());
    }
    
    /**
     * Load data from the database
     */
    private void loadData() {
        masterData = FXCollections.observableArrayList();
        databaseService.initialize();
        List<FileEvent> events = databaseService.getAllEvents();
        masterData.addAll(events);
        
        // Wrap the master data in a FilteredList
        filteredData = new FilteredList<>(masterData, p -> true);
        
        // Wrap the FilteredList in a SortedList
        SortedList<FileEvent> sortedData = new SortedList<>(filteredData);
        
        // Bind the SortedList comparator to the TableView comparator
        sortedData.comparatorProperty().bind(tableLogs.comparatorProperty());
        
        // Add sorted (and filtered) data to the table
        tableLogs.setItems(sortedData);
    }
    
    /**
     * Filter the data based on the filter criteria
     */
    private void filterData() {
        filteredData.setPredicate(createPredicate());
    }
    
    /**
     * Create a predicate for filtering the data
     * 
     * @return The predicate for filtering
     */
    private Predicate<FileEvent> createPredicate() {
        return fileEvent -> {
            // Search text filter
            String searchText = txtSearch.getText().toLowerCase();
            if (!searchText.isEmpty() && 
                !fileEvent.getFileName().toLowerCase().contains(searchText) &&
                !fileEvent.getSha256().toLowerCase().contains(searchText)) {
                return false;
            }
            
            // Event type filter
            String eventType = cmbEventType.getValue();
            if (!"All".equals(eventType) && !eventType.equals(fileEvent.getEventType())) {
                return false;
            }
            
            // Severity filter
            String severity = cmbSeverity.getValue();
            if (!"All".equals(severity)) {
                boolean isSuspicious = fileEvent.isSuspicious();
                if (("Normal".equals(severity) && isSuspicious) || 
                    ("Suspicious".equals(severity) && !isSuspicious)) {
                    return false;
                }
            }
            
            // Suspicious only filter
            if (chkSuspiciousOnly.isSelected() && !fileEvent.isSuspicious()) {
                return false;
            }
            
            return true;
        };
    }
    
    /**
     * Set up button actions
     */
    private void setupButtonActions() {
        btnExportCSV.setOnAction(event -> exportToCSV());
        btnRefresh.setOnAction(event -> refreshData());
    }
    
    /**
     * Refresh the data in the table
     */
    private void refreshData() {
        // Apply refresh animation
        AnimationUtil.pulseNode(btnRefresh, 1, 0.3);
        
        // Reload data from database
        loadData();
        
        // Show refresh status
        FXUtil.showAlert("Refresh", "Log data has been refreshed.");
    }
    
    /**
     * Export the table data to CSV
     */
    private void exportToCSV() {
        // Apply export animation
        AnimationUtil.pulseNode(btnExportCSV, 1, 0.3);
        
        try {
            // Create file chooser
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Export Logs to CSV");
            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
            fileChooser.setInitialFileName("filex_logs_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".csv");
            
            // Show save dialog
            File file = fileChooser.showSaveDialog(btnExportCSV.getScene().getWindow());
            if (file != null) {
                // Write data to CSV
                try (FileWriter writer = new FileWriter(file)) {
                    // Write header
                    writer.append("File Name,Event Type,Timestamp,SHA-256 Hash,Status\n");
                    
                    // Write data rows
                    for (FileEvent event : tableLogs.getItems()) {
                        writer.append(event.getFileName()).append(",");
                        writer.append(event.getEventType()).append(",");
                        writer.append(event.getTimestamp().format(timeFormatter)).append(",");
                        writer.append(event.getSha256()).append(",");
                        writer.append(event.isSuspicious() ? "Suspicious" : "Normal").append("\n");
                    }
                    
                    FXUtil.showAlert("Export Successful", "Logs exported to: " + file.getAbsolutePath());
                }
            }
        } catch (IOException e) {
            FXUtil.showError("Export Failed", "Failed to export logs to CSV: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Clean up resources when the controller is destroyed
     */
    public void cleanup() {
        if (monitorService != null) {
            monitorService.close();
        }
    }
}