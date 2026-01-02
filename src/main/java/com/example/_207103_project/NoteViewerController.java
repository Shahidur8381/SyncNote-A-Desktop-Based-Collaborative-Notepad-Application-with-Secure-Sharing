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
    private Button shareBtn;
    @FXML
    private Button backBtn;

    private NoteModel currentNote;
    private SharedNoteModel sharedNotePermission;
    private DatabaseManager dbManager;
    private SessionManager sessionManager;

    @FXML
    public void initialize() {
        dbManager = DatabaseManager.getInstance();
        sessionManager = SessionManager.getInstance();
    }

    public void setNoteToView(NoteModel note) {
        setNoteToView(note, null);
    }

    public void setNoteToView(NoteModel note, SharedNoteModel sharedPermission) {
        this.currentNote = note;
        this.sharedNotePermission = sharedPermission;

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

        // Handle permissions for shared notes
        if (sharedNotePermission != null) {
            // This is a shared note
            if (!sharedNotePermission.canEdit()) {
                // View-only permission - disable edit button
                editBtn.setDisable(true);
                editBtn.setStyle("-fx-opacity: 0.5;");
            }
        } else {
            // Check if current user is the owner
            int currentUserId = sessionManager.getCurrentUserId();
            if (note.getUserId() != currentUserId) {
                // Not the owner and no shared permission - disable edit
                editBtn.setDisable(true);
                editBtn.setStyle("-fx-opacity: 0.5;");
            }
        }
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
    private void onShare(ActionEvent event) {
        if (currentNote == null) {
            showAlert("Error", "No note to share!");
            return;
        }

        // Check if user is the owner
        int currentUserId = sessionManager.getCurrentUserId();
        if (currentNote.getUserId() != currentUserId) {
            showAlert("Permission Denied", "Only the note owner can share this note.");
            return;
        }

        // Create a custom dialog for sharing
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Share Note");
        dialog.setHeaderText("Share '" + currentNote.getTitle() + "' with another user");

        // Set the button types
        ButtonType shareButtonType = new ButtonType("Share", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(shareButtonType, ButtonType.CANCEL);

        // Create the username and permission input fields
        javafx.scene.layout.GridPane grid = new javafx.scene.layout.GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new javafx.geometry.Insets(20, 150, 10, 10));

        TextField usernameField = new TextField();
        usernameField.setPromptText("Username");

        ComboBox<String> permissionCombo = new ComboBox<>();
        permissionCombo.getItems().addAll("view", "edit");
        permissionCombo.setValue("view");

        grid.add(new Label("Username:"), 0, 0);
        grid.add(usernameField, 1, 0);
        grid.add(new Label("Permission:"), 0, 1);
        grid.add(permissionCombo, 1, 1);

        dialog.getDialogPane().setContent(grid);

        // Request focus on the username field by default
        javafx.application.Platform.runLater(() -> usernameField.requestFocus());

        // Show dialog and process result
        dialog.showAndWait().ifPresent(response -> {
            if (response == shareButtonType) {
                String username = usernameField.getText().trim();
                String permission = permissionCombo.getValue();

                if (username.isEmpty()) {
                    showAlert("Error", "Please enter a username.");
                    return;
                }

                // Get user by username
                UserModel targetUser = dbManager.getUserByUsername(username);
                if (targetUser == null) {
                    showAlert("Error", "User '" + username + "' not found.");
                    return;
                }

                // Check if trying to share with self
                if (targetUser.getId() == currentUserId) {
                    showAlert("Error", "You cannot share a note with yourself.");
                    return;
                }

                // Share the note
                boolean shared = dbManager.shareNote(currentNote.getId(), targetUser.getId(), permission);
                if (shared) {
                    showSuccessAlert("Success", "Note shared successfully with " + username + " (" + permission + " permission)");
                } else {
                    showAlert("Error", "Failed to share note. Please try again.");
                }
            }
        });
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

    private void showSuccessAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}

