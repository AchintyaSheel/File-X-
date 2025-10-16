package com.filex.controller;

import com.filex.service.PreferencesService;
import com.filex.util.FXUtil;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;

import java.io.File;
import java.net.URL;
import java.util.ResourceBundle;

/**
 * Controller class for the Settings view.
 * Manages application configuration and user preferences.
 * 
 * Future integration points:
 * - ConfigService: Will handle configuration persistence
 * - UserService: Will provide user-specific settings
 */
public class SettingsController implements Initializable {

    @FXML
    private VBox settingsContainer;
    
    @FXML
    private TextField txtMonitoredFolder;
    
    @FXML
    private CheckBox chkEnableMonitoring;
    
    @FXML
    private CheckBox chkEnableNotifications;
    
    @FXML
    private ComboBox<String> cmbAlertLevel;
    
    @FXML
    private ComboBox<String> cmbHashingAlgorithm;
    
    @FXML
    private Slider sliderSensitivity;
    
    private PreferencesService preferencesService;
    
    /**
     * Initialize the controller
     * 
     * @param location The location used to resolve relative paths for the root object
     * @param resources The resources used to localize the root object
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Initialize preferences service
        preferencesService = new PreferencesService();
        
        // Initialize UI components
        setupUI();
        
        // Load current settings
        loadSettings();
    }
    
    /**
     * Set up UI components
     */
    private void setupUI() {
        // Set up alert level options
        cmbAlertLevel.getItems().addAll("Low", "Medium", "High", "Critical");
        cmbAlertLevel.setValue("Medium");
        
        // Set up hashing algorithm options
        cmbHashingAlgorithm.getItems().addAll("MD5", "SHA-1", "SHA-256", "SHA-512");
        cmbHashingAlgorithm.setValue("SHA-256");
    }
    
    /**
     * Load current settings into UI
     */
    private void loadSettings() {
        txtMonitoredFolder.setText(preferencesService.getMonitoredFolder());
        chkEnableNotifications.setSelected(preferencesService.isNotificationsEnabled());
        cmbHashingAlgorithm.setValue(preferencesService.getHashingAlgorithm());
        sliderSensitivity.setValue(50);
    }
    
    /**
     * Save settings from UI
     */
    @FXML
    private void saveSettings() {
        // Update preferences service
        preferencesService.setMonitoredFolder(txtMonitoredFolder.getText());
        preferencesService.setNotificationsEnabled(chkEnableNotifications.isSelected());
        preferencesService.setHashingAlgorithm(cmbHashingAlgorithm.getValue());
        preferencesService.savePreferences();
        
        // Show confirmation
        FXUtil.showAlert("Settings Saved", "Your settings have been saved successfully.");
    }
    
    /**
     * Reset settings to defaults
     */
    @FXML
    private void resetSettings() {
        preferencesService.resetToDefaults();
        loadSettings();
        FXUtil.showAlert("Settings Reset", "Settings have been reset to default values.");
    }
    
    /**
     * Browse for monitored folder
     */
    @FXML
    private void browseFolder() {
        DirectoryChooser directoryChooser = new DirectoryChooser();
        directoryChooser.setTitle("Select Monitored Folder");
        
        // Set initial directory to current monitored folder or user home
        File initialDir = new File(preferencesService.getMonitoredFolder());
        if (initialDir.exists()) {
            directoryChooser.setInitialDirectory(initialDir);
        } else {
            directoryChooser.setInitialDirectory(new File(System.getProperty("user.home")));
        }
        
        File selectedDir = directoryChooser.showDialog(settingsContainer.getScene().getWindow());
        if (selectedDir != null) {
            txtMonitoredFolder.setText(selectedDir.getAbsolutePath());
        }
    }
}