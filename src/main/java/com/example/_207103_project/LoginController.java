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

public class LoginController {
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Label errorLabel;
    @FXML
    private Button loginBtn;
    @FXML
    private VBox loginForm;

    private DatabaseManager dbManager;

    @FXML
    public void initialize() {
        dbManager = DatabaseManager.getInstance();
        errorLabel.setText("");

        // Initial animation
        loginForm.setOpacity(0);
        loginForm.setTranslateY(30);

        FadeTransition fadeTransition = new FadeTransition(Duration.seconds(0.8), loginForm);
        fadeTransition.setToValue(1);

        TranslateTransition translateTransition = new TranslateTransition(Duration.seconds(0.8), loginForm);
        translateTransition.setToY(0);

        ParallelTransition parallelTransition = new ParallelTransition(fadeTransition, translateTransition);
        parallelTransition.setDelay(Duration.seconds(0.3));
        parallelTransition.play();
    }

    @FXML
    private void onLogin(ActionEvent event) {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();
        errorLabel.setText("");

        if (username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Please fill in all fields");
            animateNodeShake(loginForm);
            return;
        }

        UserModel user = dbManager.authenticateUser(username, password);

        if (user != null) {
            String token = JWTUtil.generateToken(user.getId(), user.getUsername());
            SessionManager.getInstance().login(token, user.getId(), user.getUsername());
            NotificationManager.showSuccess("Login Successful", "Welcome back, " + user.getUsername() + "!");
            navigateToHomePage(event);
        } else {
            errorLabel.setText("Invalid username or password");
            passwordField.clear();
            animateNodeShake(loginForm);
        }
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
    private void onRegisterLink(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/Register.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            errorLabel.setText("Failed to load registration page");
        }
    }

    private void navigateToHomePage(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/HomePage.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            errorLabel.setText("Failed to navigate to home page");
        }
    }

    @FXML
    private void onForgotPassword(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/ForgotPassword.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            errorLabel.setText("Failed to load forgot password page");
        }
    }
}
