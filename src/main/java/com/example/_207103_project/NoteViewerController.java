package com.example._207103_project;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.web.WebView;
import javafx.stage.Stage;

import java.time.format.DateTimeFormatter;

public class NoteViewerController {
    @FXML
    private Label titleLabel;
    @FXML
    private Label dateLabel;
    @FXML
    private WebView contentWebView;
    @FXML
    private Button editBtn;
    @FXML
    private Button backBtn;

    private NoteModel currentNote;
    private DatabaseManager dbManager;

    @FXML
    public void initialize() {
        dbManager = DatabaseManager.getInstance();
    }

    public void setNoteToView(NoteModel note) {
        this.currentNote = note;

        // Set title
        String title = note.getTitle().isEmpty() ? "Untitled Note" : note.getTitle();
        titleLabel.setText(title);

        // Set date information
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm");
        String createdDate = note.getCreatedAt().format(formatter);
        String updatedDate = note.getUpdatedAt().format(formatter);
        dateLabel.setText("Created: " + createdDate + " | Last Updated: " + updatedDate);

        // Display content in WebView (read-only)
        String htmlContent = note.getHtmlContent();
        if (htmlContent == null || htmlContent.trim().isEmpty()) {
            htmlContent = "<html><body><p>" + note.getContent() + "</p></body></html>";
        }

        // Add styling to make it look better
        String styledContent = "<html><head><style>" +
                "body { font-family: Arial, sans-serif; font-size: 14px; line-height: 1.6; padding: 10px; }" +
                "p { margin: 10px 0; }" +
                "</style></head><body>" +
                htmlContent.replaceAll(".*<body[^>]*>", "").replaceAll("</body>.*", "") +
                "</body></html>";

        contentWebView.getEngine().loadContent(styledContent);

        // Disable editing in WebView
        contentWebView.setContextMenuEnabled(false);
    }

    @FXML
    private void onEdit(ActionEvent event) {
        if (currentNote == null) {
            showAlert("Error", "No note to edit!");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/NoteEditor.fxml"));
            Parent root = loader.load();
            NoteEditorController controller = loader.getController();
            controller.setNoteToEdit(currentNote);
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            showAlert("Error", "Failed to open note editor: " + e.getMessage());
        }
    }

    @FXML
    private void onBack(ActionEvent event) {
        navigateToHomePage(event);
    }

    private void navigateToHomePage(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/HomePage.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            showAlert("Error", "Failed to navigate to home page: " + e.getMessage());
        }
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}

