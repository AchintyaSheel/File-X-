package com.filex.controller;

import com.filex.util.AnimationUtil;
import javafx.animation.FadeTransition;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.ResourceBundle;

/**
 * Main controller that coordinates between the sidebar and content area.
 */
public class MainController implements Initializable {

    @FXML
    private BorderPane root;
    
    @FXML
    private SidebarController sidebarController;
    
    @FXML
    private StackPane contentPane;
    
    private Map<String, Node> viewCache = new HashMap<>();
    
    // Add a field to track the last navigation time
    private long lastNavigationTime = 0;
    private static final long NAVIGATION_DELAY = 300; // 300ms delay between navigation
    
    // Add a field to store the alerts controller reference
    private AlertsController alertsController;
    
    /**
     * Initialize the controller
     * 
     * @param location The location used to resolve relative paths for the root object
     * @param resources The resources used to localize the root object
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Load the default dashboard view
        loadDefaultView();
        
        // Set up global keyboard shortcuts
        setupKeyboardShortcuts();
    }
    
    /**
     * Load the default dashboard view
     */
    private void loadDefaultView() {
        try {
            System.out.println("Loading default dashboard view...");
            Node dashboardView = getView("dashboard");
            if (dashboardView != null) {
                System.out.println("Dashboard view loaded successfully");
                // Add directly without animation for initial load
                contentPane.getChildren().add(dashboardView);
                System.out.println("Dashboard view added to content pane");
                // Ensure the view is visible
                dashboardView.setOpacity(1.0);
                // Force layout update
                dashboardView.applyCss();
            } else {
                System.err.println("Dashboard view is null");
            }
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Failed to load default dashboard view: " + e.getMessage());
        }
    }
    
    /**
     * Set up global keyboard shortcuts
     */
    private void setupKeyboardShortcuts() {
        // Add global keyboard shortcuts
        if (root.getScene() != null) {
            root.getScene().addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
                if (event.isControlDown()) {
                    switch (event.getCode()) {
                        case D:
                            navigateTo("dashboard");
                            event.consume();
                            break;
                        case L:
                            navigateTo("logs");
                            event.consume();
                            break;
                        case A:
                            navigateTo("alerts");
                            event.consume();
                            break;
                        case R:
                            navigateTo("reports");
                            event.consume();
                            break;
                        case S:
                            navigateTo("statistics");
                            event.consume();
                            break;
                        case T:
                            navigateTo("settings");
                            event.consume();
                            break;
                        case H:
                            navigateTo("help");
                            event.consume();
                            break;
                        case E:
                            // Simulate event if on dashboard
                            simulateEventOnDashboard();
                            event.consume();
                            break;
                        case F:
                            // Focus search if available
                            focusSearch();
                            event.consume();
                            break;
                        default:
                            break;
                    }
                }
            });
        }
    }
    
    /**
     * Simulate event on dashboard
     */
    private void simulateEventOnDashboard() {
        // Check if current view is dashboard
        if (!contentPane.getChildren().isEmpty()) {
            Node currentView = contentPane.getChildren().get(0);
            // If we have a way to identify the dashboard controller, we could call simulateEvent
            // For now, we'll just show a message
            System.out.println("Simulate event requested");
        }
    }
    
    /**
     * Focus search field if available in current view
     */
    private void focusSearch() {
        // Try to find a search field in the current view
        if (!contentPane.getChildren().isEmpty()) {
            Node currentView = contentPane.getChildren().get(0);
            // This is a simplified approach - in a real implementation, we would traverse the node tree
            // and look for a TextField with a specific fx:id or style class
            System.out.println("Focus search requested");
        }
    }
    
    /**
     * Get the sidebar controller
     * 
     * @return The sidebar controller
     */
    public SidebarController getSidebarController() {
        return sidebarController;
    }
    
    /**
     * Load content into the main content area with animation
     * 
     * @param content The content to load
     */
    public void loadContent(Node content) {
        System.out.println("Loading content into content pane...");
        
        // Simple approach: directly replace content
        contentPane.getChildren().clear();
        contentPane.getChildren().add(content);
        System.out.println("Content added to content pane");
        
        // Ensure the content is immediately visible
        content.setOpacity(1.0);
        
        // Apply a subtle fade-in effect to smooth the transition
        content.setOpacity(0);
        FadeTransition fadeIn = new FadeTransition(Duration.millis(150), content);
        fadeIn.setFromValue(0.0);
        fadeIn.setToValue(1.0);
        fadeIn.play();
    }
    
    /**
     * Navigate to a specific view
     * 
     * @param viewName The name of the view to navigate to
     */
    public void navigateTo(String viewName) {
        // Prevent rapid navigation clicks
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastNavigationTime < NAVIGATION_DELAY) {
            return;
        }
        lastNavigationTime = currentTime;
        
        System.out.println("Navigating to view: " + viewName);
        try {
            Node view = getView(viewName);
            if (view != null) {
                System.out.println("View loaded successfully: " + viewName);
                loadContent(view);
                
                // Update sidebar selection if sidebar controller is available
                if (sidebarController != null) {
                    // This would require the sidebar controller to have a method to select a nav item
                    // For now, we'll just print a message
                    System.out.println("Updating sidebar selection for: " + viewName);
                }
            } else {
                System.err.println("View is null: " + viewName);
            }
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Failed to load view: " + viewName + " - " + e.getMessage());
            // Fallback to dashboard
            try {
                Node dashboard = getView("dashboard");
                if (dashboard != null) {
                    loadContent(dashboard);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }
    
    /**
     * Get a view by name, loading it if necessary
     * 
     * @param viewName The name of the view
     * @return The loaded view node
     * @throws IOException If the FXML file cannot be loaded
     */
    private Node getView(String viewName) throws IOException {
        System.out.println("Getting view: " + viewName);
        // Check if view is already cached
        if (viewCache.containsKey(viewName)) {
            System.out.println("View found in cache: " + viewName);
            return viewCache.get(viewName);
        }
        
        // Load the view with controller reference
        String fxmlPath = "/fxml/" + capitalize(viewName) + ".fxml";
        System.out.println("Loading FXML from path: " + fxmlPath);
        
        // Check if resource exists
        URL resourceUrl = getClass().getResource(fxmlPath);
        if (resourceUrl == null) {
            System.err.println("FXML resource not found: " + fxmlPath);
            return null;
        }
        
        // Use FXMLLoader to get both the node and controller
        FXMLLoader loader = new FXMLLoader(resourceUrl);
        Node view = loader.load();
        Object controller = loader.getController();
        
        // Store controller reference if it's an AlertsController
        if (controller instanceof AlertsController) {
            alertsController = (AlertsController) controller;
            System.out.println("AlertsController reference stored");
        }
        
        System.out.println("FXML loaded successfully: " + fxmlPath);
        
        // Cache the view
        viewCache.put(viewName, view);
        System.out.println("View cached: " + viewName);
        
        return view;
    }
    
    /**
     * Get the alerts controller reference
     * 
     * @return The alerts controller
     */
    public AlertsController getAlertsController() {
        return alertsController;
    }

    /**
     * Capitalize the first letter of a string
     * 
     * @param str The string to capitalize
     * @return The capitalized string
     */
    private String capitalize(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }
}