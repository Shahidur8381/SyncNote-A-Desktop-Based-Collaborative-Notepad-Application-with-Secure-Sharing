package com.example._207103_project;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Controller for the Settings page.
 * Handles change password and activity log viewing.
 */
public class SettingsController {
    @FXML
    private PasswordField currentPasswordField;
    @FXML
    private PasswordField newPasswordField;
    @FXML
    private PasswordField confirmPasswordField;
    @FXML
    private Label passwordStrengthLabel;
    @FXML
    private ListView<String> activityLogListView;
    @FXML
    private Label usernameLabel;
    @FXML
    private Label emailLabel;
    @FXML
    private Label memberSinceLabel;
    @FXML
    private Label lastLoginLabel;

    private DatabaseManager dbManager;
    private SessionManager sessionManager;

    @FXML
    public void initialize() {
        dbManager = DatabaseManager.getInstance();
        sessionManager = SessionManager.getInstance();

        // Load user info
        loadUserInfo();

        // Setup password strength indicator
        if (newPasswordField != null) {
            newPasswordField.textProperty().addListener((obs, oldVal, newVal) -> {
                updatePasswordStrength(newVal);
            });
        }

        // Load activity log
        loadActivityLog();
    }

    private void loadUserInfo() {
        UserModel user = dbManager.getUserById(sessionManager.getCurrentUserId());
        if (user != null) {
            if (usernameLabel != null) {
                usernameLabel.setText(user.getUsername());
            }
            if (emailLabel != null) {
                emailLabel.setText(user.getEmail());
            }
            if (memberSinceLabel != null && user.getCreatedAt() != null) {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMMM dd, yyyy");
                memberSinceLabel.setText(user.getCreatedAt().format(formatter));
            }
            if (lastLoginLabel != null && user.getLastLogin() != null) {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm");
                lastLoginLabel.setText(user.getLastLogin().format(formatter));
            }
        }
    }

    private void updatePasswordStrength(String password) {
        if (passwordStrengthLabel == null) return;

        int strength = calculatePasswordStrength(password);
        String strengthText;
        String color;

        if (password.isEmpty()) {
            strengthText = "";
            color = "#999";
        } else if (strength < 2) {
            strengthText = "Weak";
            color = "#f44336";
        } else if (strength < 4) {
            strengthText = "Medium";
            color = "#ff9800";
        } else {
            strengthText = "Strong";
            color = "#4caf50";
        }

        passwordStrengthLabel.setText(strengthText);
        passwordStrengthLabel.setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold;");
    }

    private int calculatePasswordStrength(String password) {
        int strength = 0;
        if (password.length() >= 8) strength++;
        if (password.length() >= 12) strength++;
        if (password.matches(".*[a-z].*")) strength++;
        if (password.matches(".*[A-Z].*")) strength++;
        if (password.matches(".*\\d.*")) strength++;
        if (password.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?].*")) strength++;
        return strength;
    }

    private void loadActivityLog() {
        if (activityLogListView == null) return;

        List<ActivityLogModel> logs = dbManager.getActivityLogForUser(sessionManager.getCurrentUserId(), 50);
        
        activityLogListView.setCellFactory(param -> new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    setStyle("-fx-padding: 8 12; -fx-font-size: 12px;");
                }
            }
        });

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm");
        
        if (logs.isEmpty()) {
            activityLogListView.setItems(FXCollections.observableArrayList("No activity recorded yet."));
        } else {
            activityLogListView.setItems(FXCollections.observableArrayList(
                logs.stream()
                    .map(log -> log.getActionIcon() + " " + 
                               log.getTimestamp().format(formatter) + " - " +
                               log.getUsername() + ": " + log.getDescription())
                    .toList()
            ));
        }
    }

    @FXML
    private void onChangePassword(ActionEvent event) {
        String currentPassword = currentPasswordField.getText();
        String newPassword = newPasswordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        // Validation
        if (currentPassword.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty()) {
            NotificationManager.showError("Error", "Please fill in all password fields.");
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            NotificationManager.showError("Error", "New passwords do not match.");
            return;
        }

        if (newPassword.length() < 6) {
            NotificationManager.showError("Error", "New password must be at least 6 characters long.");
            return;
        }

        if (calculatePasswordStrength(newPassword) < 2) {
            NotificationManager.showError("Error", "Please choose a stronger password. Include uppercase, lowercase, numbers, or special characters.");
            return;
        }

        // Attempt to change password
        boolean success = dbManager.changePassword(sessionManager.getCurrentUserId(), currentPassword, newPassword);
        
        if (success) {
            NotificationManager.showSuccess("Success", "Password changed successfully!");
            currentPasswordField.clear();
            newPasswordField.clear();
            confirmPasswordField.clear();
            
            // Log activity
            dbManager.logActivity(0, sessionManager.getCurrentUserId(), 
                                 sessionManager.getCurrentUsername(), 
                                 "PASSWORD_CHANGE", "Changed account password");
            loadActivityLog();
        } else {
            NotificationManager.showError("Error", "Failed to change password. Please check your current password.");
        }
    }

    @FXML
    private void onRefreshActivityLog(ActionEvent event) {
        loadActivityLog();
        NotificationManager.showInfo("Refreshed", "Activity log has been refreshed.");
    }

    @FXML
    private void onClearActivityLog(ActionEvent event) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Clear Activity Log");
        alert.setHeaderText("Are you sure you want to clear the activity log?");
        alert.setContentText("This action cannot be undone.");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                // For now, just clear the display (not implementing actual DB clear)
                activityLogListView.setItems(FXCollections.observableArrayList("Activity log cleared."));
                NotificationManager.showSuccess("Cleared", "Activity log display cleared.");
            }
        });
    }

    @FXML
    private void onBack(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/HomePage.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            NotificationManager.showError("Error", "Failed to navigate back: " + e.getMessage());
        }
    }
}
