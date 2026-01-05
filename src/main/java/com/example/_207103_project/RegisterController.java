package com.example._207103_project;

import javafx.animation.*;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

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
    @FXML
    private VBox registerForm;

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

        // Initial animation
        registerForm.setOpacity(0);
        registerForm.setTranslateY(30);

        FadeTransition fadeTransition = new FadeTransition(Duration.seconds(0.8), registerForm);
        fadeTransition.setToValue(1);

        TranslateTransition translateTransition = new TranslateTransition(Duration.seconds(0.8), registerForm);
        translateTransition.setToY(0);

        ParallelTransition parallelTransition = new ParallelTransition(fadeTransition, translateTransition);
        parallelTransition.setDelay(Duration.seconds(0.3));
        parallelTransition.play();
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

        if (!validateInputs(username, email, password, confirmPassword, securityQuestion, securityAnswer)) {
            animateNodeShake(registerForm);
            return;
        }

        if (dbManager.isUsernameExists(username)) {
            errorLabel.setText("Username already exists");
            animateNodeShake(usernameField);
            return;
        }

        if (dbManager.isEmailExists(email)) {
            errorLabel.setText("Email already registered");
            animateNodeShake(emailField);
            return;
        }

        int userId = dbManager.registerUser(username, email, password, securityQuestion, securityAnswer);

        if (userId > 0) {
            NotificationManager.showSuccess("Registration Successful", "Welcome, " + username + "! Please login.");
            navigateToLogin(event);
        } else {
            errorLabel.setText("Registration failed. Please try again.");
            animateNodeShake(registerForm);
        }
    }

    private boolean validateInputs(String username, String email, String password, String confirmPassword, String securityQuestion, String securityAnswer) {
        if (username.isEmpty() || email.isEmpty() || password.isEmpty() || confirmPassword.isEmpty() ||
            securityQuestion == null || securityAnswer.isEmpty()) {
            errorLabel.setText("Please fill in all fields");
            return false;
        }
        if (username.length() < 3) {
            errorLabel.setText("Username must be at least 3 characters");
            return false;
        }
        if (!email.matches("^[\\w-_.+]*[\\w-_.]@([\\w]+\\.)+[\\w]+[\\w]$")) {
            errorLabel.setText("Please enter a valid email address");
            return false;
        }
        if (password.length() < 6) {
            errorLabel.setText("Password must be at least 6 characters");
            return false;
        }
        if (!password.equals(confirmPassword)) {
            errorLabel.setText("Passwords do not match");
            return false;
        }
        if (securityAnswer.length() < 2) {
            errorLabel.setText("Security answer must be at least 2 characters");
            return false;
        }
        return true;
    }

    private void animateNodeShake(Node node) {
        TranslateTransition tt = new TranslateTransition(Duration.millis(50), node);
        tt.setFromX(0);
        tt.setByX(10);
        tt.setCycleCount(6);
        tt.setAutoReverse(true);
        tt.play();
    }

    @FXML
    private void onLoginLink(ActionEvent event) {
        navigateToLogin(event);
    }

    private void navigateToLogin(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/Login.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            errorLabel.setText("Failed to load login page");
        }
    }
}
