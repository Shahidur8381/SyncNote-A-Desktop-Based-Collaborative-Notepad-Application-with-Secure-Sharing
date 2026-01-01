package com.example._207103_project;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.stage.Stage;
public class RegisterController {
    @FXML
    private TextField usernameField;
    @FXML
    private TextField emailField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private PasswordField confirmPasswordField;
    @FXML
    private ComboBox<String> securityQuestionCombo;
    @FXML
    private TextField securityAnswerField;
    @FXML
    private Label errorLabel;
    @FXML
    private Button registerBtn;
    private DatabaseManager dbManager;
    @FXML
    public void initialize() {
        dbManager = DatabaseManager.getInstance();
        errorLabel.setText("");

        // Populate security questions
        securityQuestionCombo.getItems().addAll(
            "What was the name of your first pet?",
            "What is your mother's maiden name?",
            "What city were you born in?",
            "What was the name of your first school?",
            "What is your favorite book?"
        );
    }
    @FXML
    private void onRegister(ActionEvent event) {
        String username = usernameField.getText().trim();
        String email = emailField.getText().trim();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();
        String securityQuestion = securityQuestionCombo.getValue();
        String securityAnswer = securityAnswerField.getText().trim();
        errorLabel.setText("");
        if (username.isEmpty() || email.isEmpty() || password.isEmpty() || confirmPassword.isEmpty() ||
            securityQuestion == null || securityAnswer.isEmpty()) {
            errorLabel.setText("Please fill in all fields");
            return;
        }
        if (username.length() < 3) {
            errorLabel.setText("Username must be at least 3 characters");
            return;
        }
        if (!email.contains("@") || !email.contains(".")) {
            errorLabel.setText("Please enter a valid email address");
            return;
        }
        if (password.length() < 6) {
            errorLabel.setText("Password must be at least 6 characters");
            return;
        }
        if (!password.equals(confirmPassword)) {
            errorLabel.setText("Passwords do not match");
            return;
        }
        if (securityAnswer.length() < 2) {
            errorLabel.setText("Security answer must be at least 2 characters");
            return;
        }
        if (dbManager.isUsernameExists(username)) {
            errorLabel.setText("Username already exists");
            return;
        }
        if (dbManager.isEmailExists(email)) {
            errorLabel.setText("Email already registered");
            return;
        }
        int userId = dbManager.registerUser(username, email, password, securityQuestion, securityAnswer);
        if (userId > 0) {
            showSuccessAndNavigateToLogin(event);
        } else {
            errorLabel.setText("Registration failed. Please try again.");
        }
    }
    @FXML
    private void onLoginLink(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/Login.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            errorLabel.setText("Failed to load login page");
        }
    }
    private void showSuccessAndNavigateToLogin(ActionEvent event) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Registration Successful");
        alert.setHeaderText(null);
        alert.setContentText("Account created successfully! Please login.");
        alert.showAndWait();
        onLoginLink(event);
    }
}
