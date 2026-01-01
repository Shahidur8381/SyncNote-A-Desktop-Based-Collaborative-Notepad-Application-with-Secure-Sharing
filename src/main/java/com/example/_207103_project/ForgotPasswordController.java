package com.example._207103_project;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class ForgotPasswordController {
    @FXML
    private TextField usernameField;
    @FXML
    private VBox securitySection;
    @FXML
    private Label securityQuestionLabel;
    @FXML
    private TextField securityAnswerField;
    @FXML
    private VBox newPasswordSection;
    @FXML
    private PasswordField newPasswordField;
    @FXML
    private PasswordField confirmPasswordField;
    @FXML
    private Label errorLabel;
    @FXML
    private Label successLabel;
    @FXML
    private Button nextBtn;

    private DatabaseManager dbManager;
    private int currentStep = 1; // 1: username, 2: security answer, 3: new password
    private String username;

    @FXML
    public void initialize() {
        dbManager = DatabaseManager.getInstance();
        errorLabel.setText("");
        successLabel.setText("");
    }

    @FXML
    private void onNext(ActionEvent event) {
        errorLabel.setText("");
        successLabel.setText("");

        if (currentStep == 1) {
            // Step 1: Verify username and show security question
            username = usernameField.getText().trim();

            if (username.isEmpty()) {
                errorLabel.setText("Please enter your username");
                return;
            }

            UserModel user = dbManager.getUserByUsername(username);
            if (user == null) {
                errorLabel.setText("Username not found");
                return;
            }

            if (user.getSecurityQuestion() == null || user.getSecurityQuestion().isEmpty()) {
                errorLabel.setText("No security question set for this account");
                return;
            }

            // Show security question
            securityQuestionLabel.setText(user.getSecurityQuestion());
            usernameField.setDisable(true);
            securitySection.setVisible(true);
            securitySection.setManaged(true);
            nextBtn.setText("Verify Answer");
            currentStep = 2;

        } else if (currentStep == 2) {
            // Step 2: Verify security answer
            String answer = securityAnswerField.getText().trim();

            if (answer.isEmpty()) {
                errorLabel.setText("Please enter your security answer");
                return;
            }

            if (!dbManager.verifySecurityAnswer(username, answer)) {
                errorLabel.setText("Incorrect security answer");
                securityAnswerField.clear();
                return;
            }

            // Show new password fields
            securityAnswerField.setDisable(true);
            newPasswordSection.setVisible(true);
            newPasswordSection.setManaged(true);
            nextBtn.setText("Reset Password");
            currentStep = 3;

        } else if (currentStep == 3) {
            // Step 3: Reset password
            String newPassword = newPasswordField.getText();
            String confirmPassword = confirmPasswordField.getText();

            if (newPassword.isEmpty() || confirmPassword.isEmpty()) {
                errorLabel.setText("Please fill in all fields");
                return;
            }

            if (newPassword.length() < 6) {
                errorLabel.setText("Password must be at least 6 characters");
                return;
            }

            if (!newPassword.equals(confirmPassword)) {
                errorLabel.setText("Passwords do not match");
                return;
            }

            if (dbManager.updatePassword(username, newPassword)) {
                successLabel.setText("Password reset successful! Redirecting to login...");
                nextBtn.setDisable(true);

                // Navigate to login after a short delay
                new Thread(() -> {
                    try {
                        Thread.sleep(2000);
                        javafx.application.Platform.runLater(() -> onBackToLogin(event));
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }).start();
            } else {
                errorLabel.setText("Failed to reset password. Please try again.");
            }
        }
    }

    @FXML
    private void onBackToLogin(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/Login.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            errorLabel.setText("Failed to navigate to login page");
        }
    }
}

