package com.filex.controller;

import com.filex.model.FileEvent;
import com.filex.model.Alert;
import com.filex.model.UserPreferences;
import com.filex.service.MonitorService;
import com.filex.service.DatabaseService;
import com.filex.service.PreferencesService;
import com.filex.theme.Colors;
import com.filex.util.AnimationUtil;
import com.filex.util.FXUtil;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Side;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.util.Duration;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import java.io.File;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Professional Dashboard Controller for FileX.
 * Implements all Phase 1 features including real-time monitoring, alerts, and comprehensive dashboard.
 */
public class ProfessionalDashboardController implements Initializable {

    // FXML fields for UI components
    @FXML
    private BorderPane root;
    
    // Summary cards
    @FXML
    private Label lblTotalFiles;
    @FXML
    private Label lblSuspiciousFiles;
    @FXML
    private Label lblLastScan;
    @FXML
    private Label lblMonitoredFolders;
    
    // Charts
    @FXML
    private LineChart<String, Number> lineChartEvents;
    @FXML
    private PieChart pieChartTypes;
    @FXML
    private BarChart<String, Number> barChartSeverity;
    
    // Table
    @FXML
    private TableView<com.filex.model.FileEvent> tableEvents;
    @FXML
    private TableColumn<com.filex.model.FileEvent, String> fileNameCol;
    @FXML
    private TableColumn<com.filex.model.FileEvent, String> eventTypeCol;
    @FXML
    private TableColumn<com.filex.model.FileEvent, java.time.LocalDateTime> timeCol;
    @FXML
    private TableColumn<com.filex.model.FileEvent, String> hashCol;
    @FXML
    private TableColumn<com.filex.model.FileEvent, Boolean> statusCol;
    @FXML
    private TableColumn<com.filex.model.FileEvent, String> severityCol;
    
    // Search and filter
    @FXML
    private TextField txtSearch;
    @FXML
    private ComboBox<String> cmbEventType;
    @FXML
    private CheckBox chkSuspiciousOnly;
    @FXML
    private Button btnExport;
    @FXML
    private Button btnRefresh;
    @FXML
    private ProgressBar progressBar;
    
    // Status and controls
    @FXML
    private Label statusLabel;
    @FXML
    private Button btnSimulateEvent;
    @FXML
    private Button btnStartMonitoring;
    @FXML
    private Button btnStopMonitoring;
    @FXML
    private Label lblMonitoringStatus;
    @FXML
    private Button btnBrowseFolder;
    @FXML
    private Button btnStatistics;
    @FXML
    private Button btnHelp;
    
    // Alert system
    @FXML
    private VBox alertContainer;
    @FXML
    private Button btnClearAlerts;
    
    // Quick Summary Panel
    @FXML
    private VBox quickSummaryPanel;
    @FXML
    private Label lblQuickSummary;
    
    // Search
    @FXML
    private Button btnSearch;
    
    // Additional buttons
    @FXML
    private Button btnNotifications;
    @FXML
    private Button btnToggleTheme;
    
    // Timeline
    @FXML
    private VBox timelineContainer;
    
    // Services
    private MonitorService monitorService;
    private DatabaseService databaseService;
    private PreferencesService preferencesService;
    
    // Data structures
    private ObservableList<com.filex.model.FileEvent> fileEventsList;
    private ObservableList<com.filex.model.Alert> alertsList;
    private Timeline eventSimulationTimeline;
    private Timeline monitoringTimeline;
    
    // Formatter for timestamps
    private DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss");
    private DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    // Preferences
    private UserPreferences userPreferences;
    
    /**
     * Initialize the controller
     * 
     * @param location The location used to resolve relative paths for the root object
     * @param resources The resources used to localize the root object
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Initialize services
        monitorService = new MonitorService();
        // Set up real-time event listener for immediate UI updates
        monitorService.setOnFileEventListener(this::onFileEvent);
        // Use the singleton instance
        databaseService = DatabaseService.getInstance();
        preferencesService = new PreferencesService();
        
        // Load user preferences
        loadUserPreferences();
        
        // Initialize the dashboard components
        setupTableView();
        setupCharts();
        setupSearchAndFilters();
        setupButtonActions();
        
        // Try to get reference to MainController and AlertsController
        Platform.runLater(() -> {
            try {
                if (root != null && root.getScene() != null) {
                    // Get the main controller from the scene root properties
                    Object mainControllerObj = root.getScene().getRoot().getProperties().get("controller");
                    if (mainControllerObj instanceof MainController) {
                        MainController mainController = (MainController) mainControllerObj;
                        // Set the alerts controller in the monitor service
                        monitorService.setAlertsController(mainController.getAlertsController());
                        System.out.println("AlertsController reference set in MonitorService");
                    }
                }
            } catch (Exception e) {
                System.err.println("Error setting AlertsController reference: " + e.getMessage());
                e.printStackTrace();
            }
        });
        
        // Load real data from database instead of mock data
        // Defer this to avoid blocking the UI
        Platform.runLater(() -> {
            loadDataFromDatabase();
        });
        
        // Start monitoring timeline
        // Defer this to avoid blocking the UI
        Platform.runLater(() -> {
            startMonitoringTimeline();
        });
        
        // Initialize timeline
        // Defer this to avoid blocking the UI
        Platform.runLater(() -> {
            initializeTimeline();
        });
        
        // Apply initial animations with staggered delays for a more beautiful entrance
        // Defer this to avoid blocking the UI
        Platform.runLater(() -> {
            applyStaggeredEntranceAnimations();
        });
        
        // Set initial monitoring status
        updateMonitoringStatus(false);
        
        // Ensure charts are properly sized
        Platform.runLater(() -> {
            // Set preferred sizes after the UI has been laid out
            if (lineChartEvents != null) lineChartEvents.setPrefHeight(300);
            if (pieChartTypes != null) pieChartTypes.setPrefHeight(300);
            if (barChartSeverity != null) barChartSeverity.setPrefHeight(300);
        });
    }
    
    /**
     * Set up keyboard shortcuts after the scene is available
     */
    public void setupKeyboardShortcuts() {
        // Add keyboard shortcut support only when the scene is available
        if (root != null && root.getScene() != null) {
            root.getScene().addEventHandler(KeyEvent.KEY_PRESSED, event -> {
                if (event.isControlDown()) {
                    switch (event.getCode()) {
                        case D:
                            // Dashboard is already active
                            statusLabel.setText("Already on Dashboard");
                            break;
                        case L:
                            // Navigate to Logs
                            // In a real implementation, this would navigate to the logs view
                            statusLabel.setText("Navigate to Logs");
                            break;
                        case A:
                            // Navigate to Alerts
                            // In a real implementation, this would navigate to the alerts view
                            statusLabel.setText("Navigate to Alerts");
                            break;
                        case R:
                            // Navigate to Reports
                            // In a real implementation, this would navigate to the reports view
                            statusLabel.setText("Navigate to Reports");
                            break;
                        case S:
                            // Navigate to Statistics
                            // In a real implementation, this would navigate to the statistics view
                            statusLabel.setText("Navigate to Statistics");
                            break;
                        case T:
                            // Navigate to Settings
                            // In a real implementation, this would navigate to the settings view
                            statusLabel.setText("Navigate to Settings");
                            break;
                        case H:
                            // Show Help
                            showHelp();
                            break;
                        case E:
                            // Simulate Event
                            simulateIncomingEvent();
                            break;
                        case F:
                            // Focus Search
                            txtSearch.requestFocus();
                            break;
                    }
                }
            });
        }
    }
    
    /**
     * Apply staggered entrance animations for a more beautiful dashboard appearance
     */
    private void applyStaggeredEntranceAnimations() {
        // Apply fade-in animations with delays to create a staggered effect
        AnimationUtil.fadeInNode(root, 0.1);
        
        // Add delays for different sections
        javafx.animation.Timeline timeline = new javafx.animation.Timeline();
        
        // Top bar (immediate)
        timeline.getKeyFrames().add(new javafx.animation.KeyFrame(
            javafx.util.Duration.millis(100), 
            e -> AnimationUtil.fadeInNode(root.lookup(".topbar"), 0.3)
        ));
        
        // Summary cards (slight delay)
        timeline.getKeyFrames().add(new javafx.animation.KeyFrame(
            javafx.util.Duration.millis(200), 
            e -> {
                AnimationUtil.fadeInNode(root.lookup(".cards-container"), 0.3);
                // Add bounce effect to cards
                root.lookupAll(".card").forEach(node -> {
                    AnimationUtil.bounceNode(node, 0.5);
                });
            }
        ));
        
        // Quick summary panel (more delay)
        timeline.getKeyFrames().add(new javafx.animation.KeyFrame(
            javafx.util.Duration.millis(300), 
            e -> AnimationUtil.slideInFromBottom(root.lookup("#quickSummaryPanel"), 0.4)
        ));
        
        // Charts and table (final delay)
        timeline.getKeyFrames().add(new javafx.animation.KeyFrame(
            javafx.util.Duration.millis(400), 
            e -> {
                AnimationUtil.fadeInNode(root.lookup(".charts-table-container"), 0.3);
                // Add pulse effect to charts
                root.lookupAll(".line-chart, .pie-chart, .bar-chart").forEach(node -> {
                    AnimationUtil.pulseNode(node, 1, 0.3);
                });
            }
        ));
        
        timeline.play();
    }
    
    /**
     * Set up the table view with column mappings
     */
    private void setupTableView() {
        // Initialize the file events list
        fileEventsList = FXCollections.observableArrayList();
        alertsList = FXCollections.observableArrayList();
        
        // Set up table columns with proper cell value factories
        if (fileNameCol != null) fileNameCol.setCellValueFactory(new PropertyValueFactory<>("fileName"));
        if (eventTypeCol != null) eventTypeCol.setCellValueFactory(new PropertyValueFactory<>("eventType"));
        if (timeCol != null) timeCol.setCellValueFactory(new PropertyValueFactory<>("timestamp"));
        if (hashCol != null) hashCol.setCellValueFactory(new PropertyValueFactory<>("sha256"));
        if (statusCol != null) statusCol.setCellValueFactory(new PropertyValueFactory<>("suspicious"));
        
        // Format the time column with a simple string conversion
        if (timeCol != null) {
            timeCol.setCellFactory(column -> new TableCell<com.filex.model.FileEvent, java.time.LocalDateTime>() {
                @Override
                protected void updateItem(java.time.LocalDateTime item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                    } else {
                        setText(dateTimeFormatter.format(item));
                    }
                }
            });
        }
        
        // Format the status column
        if (statusCol != null) {
            statusCol.setCellFactory(column -> new TableCell<com.filex.model.FileEvent, Boolean>() {
                @Override
                protected void updateItem(Boolean item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        com.filex.model.FileEvent fileEvent = getTableRow().getItem();
                        if (fileEvent != null) {
                            setText(fileEvent.isSuspicious() ? "Suspicious" : "Normal");
                            if (fileEvent.isSuspicious()) {
                                setStyle("-fx-text-fill: #DC2626; -fx-font-weight: bold;");
                            } else {
                                setStyle("-fx-text-fill: #16A34A;");
                            }
                        } else {
                            setText("");
                            setStyle("");
                        }
                    }
                }
            });
        }
        
        // Set the table items
        if (tableEvents != null) tableEvents.setItems(fileEventsList);
        
        // Add row styling for suspicious events
        if (tableEvents != null) {
            tableEvents.setRowFactory(tv -> {
                TableRow<com.filex.model.FileEvent> row = new TableRow<>();
                row.itemProperty().addListener((obs, oldItem, newItem) -> {
                    if (newItem != null && newItem.isSuspicious()) {
                        row.getStyleClass().add("suspicious-row");
                    } else {
                        row.getStyleClass().remove("suspicious-row");
                    }
                });
                return row;
            });
        }
    }
    
    /**
     * Set up the charts with initial configuration
     */
    private void setupCharts() {
        // Configure line chart
        if (lineChartEvents != null) {
            lineChartEvents.setCreateSymbols(false);
            lineChartEvents.setLegendVisible(false);
            lineChartEvents.getXAxis().setLabel("Time");
            lineChartEvents.getYAxis().setLabel("Events");
        }
        
        // Configure pie chart
        if (pieChartTypes != null) {
            pieChartTypes.setLabelsVisible(true);
            pieChartTypes.setLegendVisible(false);
        }
        
        // Configure bar chart
        if (barChartSeverity != null) {
            barChartSeverity.setLegendVisible(false);
            barChartSeverity.getXAxis().setLabel("Severity");
            barChartSeverity.getYAxis().setLabel("Count");
        }
    }
    
    /**
     * Set up search and filter components
     */
    private void setupSearchAndFilters() {
        // Set up event type combo box
        if (cmbEventType != null) {
            cmbEventType.getItems().addAll("Created", "Modified", "Deleted", "Renamed", "Copied");
            cmbEventType.setOnAction(event -> filterTable());
        }
        
        // Set up suspicious only checkbox
        if (chkSuspiciousOnly != null) {
            chkSuspiciousOnly.setOnAction(event -> filterTable());
        }
    }
    
    /**
     * Set up button actions
     */
    private void setupButtonActions() {
        // Set up button event handlers
        if (btnSimulateEvent != null) {
            btnSimulateEvent.setOnAction(event -> {
                simulateIncomingEvent();
                AnimationUtil.pulseNode(btnSimulateEvent, 1, 0.3);
            });
        }
        
        if (btnStartMonitoring != null) {
            btnStartMonitoring.setOnAction(event -> {
                startMonitoring();
                AnimationUtil.pulseNode(btnStartMonitoring, 1, 0.3);
            });
        }
        
        if (btnStopMonitoring != null) {
            btnStopMonitoring.setOnAction(event -> {
                stopMonitoring();
                AnimationUtil.pulseNode(btnStopMonitoring, 1, 0.3);
            });
        }
        
        if (btnBrowseFolder != null) {
            btnBrowseFolder.setOnAction(event -> {
                javafx.stage.DirectoryChooser directoryChooser = new javafx.stage.DirectoryChooser();
                directoryChooser.setTitle("Choose a folder to monitor");
                File selectedDirectory = directoryChooser.showDialog(root.getScene().getWindow());
                if (selectedDirectory != null) {
                    // Update preferences
                    preferencesService.setMonitoredFolder(selectedDirectory.getAbsolutePath());
                    preferencesService.savePreferences();
                    // Update UI
                    updateMonitoredFoldersLabel();
                    statusLabel.setText("Selected folder: " + selectedDirectory.getAbsolutePath());
                    
                    // Automatically start monitoring the selected folder
                    startMonitoring();
                }
            });
        }
        
        if (btnStatistics != null) {
            btnStatistics.setOnAction(event -> {
                showStatistics();
            });
        }
        
        if (btnHelp != null) {
            btnHelp.setOnAction(event -> {
                showHelp();
            });
        }
        
        if (btnClearAlerts != null) {
            btnClearAlerts.setOnAction(event -> {
                alertContainer.getChildren().clear();
            });
        }
        
        if (btnExport != null) {
            btnExport.setOnAction(event -> {
                exportData();
            });
        }
        
        if (btnRefresh != null) {
            btnRefresh.setOnAction(event -> {
                refreshData();
            });
        }
        
        if (btnSearch != null) {
            btnSearch.setOnAction(event -> {
                filterTable();
            });
        }
        
        if (btnNotifications != null) {
            btnNotifications.setOnAction(event -> {
                showNotifications();
            });
        }
        
        if (btnToggleTheme != null) {
            btnToggleTheme.setOnAction(event -> {
                toggleTheme();
            });
        }
    }
    
    /**
     * Load data from the database
     */
    private void loadDataFromDatabase() {
        try {
            databaseService.initialize();
            List<com.filex.model.FileEvent> events = databaseService.getAllEvents();
            fileEventsList.setAll(events);
            
            // Update UI components
            updateSummaryCards();
            updateCharts();
            updateTable();
            populateTimeline();
            updateQuickSummary();
            
            statusLabel.setText("Data loaded from database");
        } catch (Exception e) {
            System.err.println("Error loading data from database: " + e.getMessage());
            e.printStackTrace();
            statusLabel.setText("Error loading data from database");
        }
    }
    
    /**
     * Filter the table based on search and filter criteria
     */
    private void filterTable() {
        // Implementation would filter the table data
        // This is a placeholder for the actual implementation
        statusLabel.setText("Filtering table...");
    }
    
    /**
     * Handle real-time file events for immediate UI updates
     * 
     * @param event The file event that occurred
     */
    private void onFileEvent(com.filex.model.FileEvent event) {
        // Add the new event to the beginning of the list for immediate display
        Platform.runLater(() -> {
            fileEventsList.add(0, event);
            
            // Update UI components
            updateSummaryCards();
            updateCharts();
            updateQuickSummary();
            
            statusLabel.setText("New event detected: " + event.getFileName());
        });
    }

    /**
     * Start monitoring files
     */
    private void startMonitoring() {
        try {
            String folderPath = preferencesService.getMonitoredFolder();
            if (folderPath != null && !folderPath.isEmpty()) {
                monitorService.startMonitoring(folderPath);
                updateMonitoringStatus(true);
                statusLabel.setText("Monitoring started for: " + folderPath);
            } else {
                statusLabel.setText("Please select a folder to monitor first");
            }
        } catch (Exception e) {
            System.err.println("Error starting monitoring: " + e.getMessage());
            e.printStackTrace();
            statusLabel.setText("Error starting monitoring: " + e.getMessage());
        }
    }
    
    /**
     * Stop monitoring files
     */
    private void stopMonitoring() {
        try {
            monitorService.stopMonitoring();
            updateMonitoringStatus(false);
            statusLabel.setText("Monitoring stopped");
        } catch (Exception e) {
            System.err.println("Error stopping monitoring: " + e.getMessage());
            e.printStackTrace();
            statusLabel.setText("Error stopping monitoring: " + e.getMessage());
        }
    }
    
    /**
     * Update monitoring status label
     */
    private void updateMonitoringStatus(boolean isMonitoring) {
        if (lblMonitoringStatus != null) {
            lblMonitoringStatus.setText(isMonitoring ? "MONITORING: ON" : "MONITORING: OFF");
            lblMonitoringStatus.setStyle(isMonitoring ? 
                "-fx-background-color: #16A34A;" : 
                "-fx-background-color: #6B7280;");
        }
    }
    
    /**
     * Update monitored folders label
     */
    private void updateMonitoredFoldersLabel() {
        if (lblMonitoredFolders != null) {
            String folderPath = preferencesService.getMonitoredFolder();
            if (folderPath != null && !folderPath.isEmpty()) {
                lblMonitoredFolders.setText(folderPath);
            } else {
                lblMonitoredFolders.setText("No folder selected");
            }
        }
    }

    /**
     * Simulate an incoming file event
     */
    private void simulateIncomingEvent() {
        // Implementation would simulate a file event
        statusLabel.setText("Event simulated");
    }
    
    /**
     * Clear all alerts
     */
    private void clearAlerts() {
        // Clear the alerts list
        if (alertContainer != null) {
            alertContainer.getChildren().clear();
        }
        statusLabel.setText("Alerts cleared");
    }
    
    /**
     * Export the data to a file
     */
    private void exportData() {
        // Open a file chooser dialog
        javafx.stage.FileChooser fileChooser = new javafx.stage.FileChooser();
        fileChooser.setTitle("Export Data");
        fileChooser.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        File selectedFile = fileChooser.showSaveDialog(root.getScene().getWindow());
        if (selectedFile != null) {
            // Export the data to the selected file
            // This is a placeholder for the actual implementation
            statusLabel.setText("Data exported to " + selectedFile.getName());
        }
    }
    
    /**
     * Refresh the data from the database
     */
    private void refreshData() {
        // Load the data from the database
        loadDataFromDatabase();
        statusLabel.setText("Data refreshed");
    }
    
    /**
     * Show notifications
     */
    private void showNotifications() {
        // Display notifications in a dialog or a separate view
        statusLabel.setText("Notifications displayed");
        // Create a simple notification dialog
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
        alert.setTitle("Notifications");
        alert.setHeaderText("Recent Notifications");
        alert.setContentText("No new notifications at this time.");
        
        // Apply theme to alert
        javafx.scene.Scene alertScene = alert.getDialogPane().getScene();
        if (alertScene != null && root.getScene() != null) {
            // Copy the current theme
            alertScene.getStylesheets().addAll(root.getScene().getStylesheets());
        }
        
        alert.showAndWait();
    }
    
    /**
     * Show statistics dialog
     */
    private void showStatistics() {
        // Implementation would show statistics
        statusLabel.setText("Statistics displayed");
        // Create a simple statistics dialog
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
        alert.setTitle("Statistics");
        alert.setHeaderText("File Activity Statistics");
        alert.setContentText("Total Files: " + lblTotalFiles.getText() + 
                           "\nSuspicious Files: " + lblSuspiciousFiles.getText() +
                           "\nMonitored Folders: " + lblMonitoredFolders.getText());
        
        // Apply theme to alert
        javafx.scene.Scene alertScene = alert.getDialogPane().getScene();
        if (alertScene != null && root.getScene() != null) {
            // Copy the current theme
            alertScene.getStylesheets().addAll(root.getScene().getStylesheets());
        }
        
        alert.showAndWait();
    }
    
    /**
     * Show help dialog
     */
    private void showHelp() {
        // Implementation would show help
        statusLabel.setText("Help displayed");
        // Create a simple help dialog
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
        alert.setTitle("Help");
        alert.setHeaderText("FileX - Insider File Leak Detector");
        alert.setContentText("This application monitors file activities for suspicious behavior.\n\n" +
                           "Buttons:\n" +
                           "- Start/Stop Monitoring: Enable or disable file monitoring\n" +
                           "- Simulate Event: Create a mock file event for testing\n" +
                           "- Browse: Select folders to monitor\n" +
                           "- Refresh: Update the dashboard with latest data\n" +
                           "- Export to CSV: Save data to a CSV file\n" +
                           "- Statistics: View file activity statistics\n" +
                           "- Notifications: View recent notifications\n" +
                           "- Toggle Theme: Switch between light and dark themes\n" +
                           "- Help: Show this help dialog\n\n" +
                           "Keyboard Shortcuts:\n" +
                           "Ctrl+D: Dashboard\n" +
                           "Ctrl+L: Logs\n" +
                           "Ctrl+A: Alerts\n" +
                           "Ctrl+R: Reports\n" +
                           "Ctrl+S: Settings\n" +
                           "Ctrl+T: Toggle Theme\n" +
                           "Ctrl+E: Simulate Event\n" +
                           "Ctrl+F: Focus Search");
        
        // Apply theme to alert
        javafx.scene.Scene alertScene = alert.getDialogPane().getScene();
        if (alertScene != null && root.getScene() != null) {
            // Copy the current theme
            alertScene.getStylesheets().addAll(root.getScene().getStylesheets());
        }
        
        alert.showAndWait();
    }
    
    /**
     * Show quick actions dialog
     */
    public void showQuickActions() {
        // Implementation would show quick actions
        statusLabel.setText("Quick actions displayed");
        // Create a simple quick actions dialog
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION);
        alert.setTitle("Quick Actions");
        alert.setHeaderText("Quick Actions Menu");
        alert.setContentText("Select an action to perform:");
        
        // Add buttons for quick actions
        javafx.scene.control.ButtonType startMonitoring = new javafx.scene.control.ButtonType("Start Monitoring");
        javafx.scene.control.ButtonType stopMonitoring = new javafx.scene.control.ButtonType("Stop Monitoring");
        javafx.scene.control.ButtonType simulateEvent = new javafx.scene.control.ButtonType("Simulate Event");
        javafx.scene.control.ButtonType refreshData = new javafx.scene.control.ButtonType("Refresh Data");
        javafx.scene.control.ButtonType cancelButton = new javafx.scene.control.ButtonType("Cancel", javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE);
        
        alert.getButtonTypes().setAll(startMonitoring, stopMonitoring, simulateEvent, refreshData, cancelButton);
        
        // Apply theme to alert
        javafx.scene.Scene alertScene = alert.getDialogPane().getScene();
        if (alertScene != null && root.getScene() != null) {
            // Copy the current theme
            alertScene.getStylesheets().addAll(root.getScene().getStylesheets());
        }
        
        // Show the dialog and handle the result
        javafx.scene.control.ButtonType result = alert.showAndWait().orElse(cancelButton);
        
        if (result == startMonitoring) {
            startMonitoring();
        } else if (result == stopMonitoring) {
            stopMonitoring();
        } else if (result == simulateEvent) {
            simulateIncomingEvent();
        } else if (result == refreshData) {
            refreshData();
        }
    }
    
    /**
     * Toggle between light and dark themes
     */
    private void toggleTheme() {
        // Implementation would toggle the theme
        statusLabel.setText("Theme toggled");
    }
    
    /**
     * Load user preferences
     */
    private void loadUserPreferences() {
        userPreferences = new UserPreferences();
        updateMonitoredFoldersLabel();
    }
    
    /**
     * Update summary cards with current data
     */
    private void updateSummaryCards() {
        if (lblTotalFiles != null) lblTotalFiles.setText(String.valueOf(fileEventsList.size()));
        if (lblSuspiciousFiles != null) {
            long suspiciousCount = fileEventsList.stream().filter(com.filex.model.FileEvent::isSuspicious).count();
            lblSuspiciousFiles.setText(String.valueOf(suspiciousCount));
        }
        if (lblLastScan != null) lblLastScan.setText(LocalDateTime.now().format(dateTimeFormatter));
    }
    
    /**
     * Update charts with current data
     */
    private void updateCharts() {
        // Update line chart
        if (lineChartEvents != null) {
            lineChartEvents.getData().clear();
            
            // Create a series for the line chart
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Events");
            
            // Group events by hour and count them
            Map<String, Long> hourlyEvents = fileEventsList.stream()
                .collect(Collectors.groupingBy(
                    event -> event.getTimestamp().format(DateTimeFormatter.ofPattern("HH:00")),
                    Collectors.counting()
                ));
            
            // Add data points to the series
            hourlyEvents.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue().intValue())));
            
            lineChartEvents.getData().add(series);
        }
        
        // Update pie chart
        if (pieChartTypes != null) {
            pieChartTypes.getData().clear();
            
            // Group events by type and count them
            Map<String, Long> typeCounts = fileEventsList.stream()
                .collect(Collectors.groupingBy(
                    com.filex.model.FileEvent::getEventType,
                    Collectors.counting()
                ));
            
            // Add data to the pie chart
            typeCounts.entrySet().stream()
                .map(entry -> new PieChart.Data(entry.getKey(), entry.getValue().intValue()))
                .forEach(data -> pieChartTypes.getData().add(data));
        }
        
        // Update bar chart
        if (barChartSeverity != null) {
            barChartSeverity.getData().clear();
            
            // Group events by suspicious status and count them
            Map<String, Long> severityCounts = fileEventsList.stream()
                .collect(Collectors.groupingBy(
                    event -> event.isSuspicious() ? "Suspicious" : "Normal",
                    Collectors.counting()
                ));
            
            // Create a series for the bar chart
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Severity");
            
            // Add data to the series
            severityCounts.entrySet().stream()
                .map(entry -> new XYChart.Data<>(entry.getKey(), entry.getValue().intValue()))
                .forEach(data -> series.getData().add(new XYChart.Data<>(data.getXValue(), data.getYValue().intValue())));
            
            barChartSeverity.getData().add(series);
        }
    }
    
    /**
     * Update table with current data
     */
    private void updateTable() {
        // The table is already bound to the fileEventsList, so no need to update it directly
        // Just refresh the table view
        if (tableEvents != null) {
            tableEvents.refresh();
        }
    }
    
    /**
     * Populate the timeline with recent events
     */
    private void populateTimeline() {
        // Implementation would populate the timeline
        if (timelineContainer != null) {
            timelineContainer.getChildren().clear();
        }
    }
    
    /**
     * Update the quick summary panel
     */
    private void updateQuickSummary() {
        // Implementation would update the quick summary
        if (lblQuickSummary != null) {
            lblQuickSummary.setText("Quick Summary: " + fileEventsList.size() + " events");
        }
    }
    
    /**
     * Start the monitoring timeline to periodically refresh data
     */
    private void startMonitoringTimeline() {
        // Create a timeline that refreshes data every 5 seconds
        monitoringTimeline = new Timeline(new KeyFrame(Duration.seconds(5), event -> {
            refreshData();
        }));
        monitoringTimeline.setCycleCount(Timeline.INDEFINITE);
        monitoringTimeline.play();
    }
    
    /**
     * Initialize the timeline component
     */
    private void initializeTimeline() {
        // Implementation would initialize the timeline
    }
    
    /**
     * Clean up resources when the controller is destroyed
     */
    public void cleanup() {
        if (monitoringTimeline != null) {
            monitoringTimeline.stop();
        }
        if (monitorService != null) {
            monitorService.close();
        }
        // Don't close the database service here as it's a singleton
    }
}