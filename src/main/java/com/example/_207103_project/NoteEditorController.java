package com.example._207103_project;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.web.HTMLEditor;
import javafx.stage.Stage;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
public class NoteEditorController {
    @FXML
    private TextField titleField;
    @FXML
    private HTMLEditor contentEditor;
    @FXML
    private Label statusLabel;
    @FXML
    private Label lastSavedLabel;
    @FXML
    private Button saveBtn;
    private DatabaseManager dbManager;
    private NoteModel currentNote;
    private SessionManager sessionManager;
    @FXML
    public void initialize() {
        dbManager = DatabaseManager.getInstance();
        sessionManager = SessionManager.getInstance();
        contentEditor.setHtmlText("");
        titleField.textProperty().addListener((obs, oldVal, newVal) -> {
            statusLabel.setText("Modified");
        });
    }
    public void setNoteToEdit(NoteModel note) {
        this.currentNote = note;
        titleField.setText(note.getTitle());
        contentEditor.setHtmlText(note.getHtmlContent());
        statusLabel.setText("Loaded");
        updateLastSavedLabel(note.getUpdatedAt());
    }
    @FXML
    private void onSave(ActionEvent event) {
        String title = titleField.getText().trim();
        String htmlContent = contentEditor.getHtmlText();
        String plainContent = extractPlainText(htmlContent);
        if (title.isEmpty()) {
            title = "Untitled Note";
        }
        if (plainContent.trim().isEmpty()) {
            showAlert("Warning", "Note content is empty!");
            return;
        }

        int currentUserId = sessionManager.getCurrentUserId();

        if (currentUserId <= 0) {
            showAlert("Error", "You must be logged in to save notes. Please login first.");
            return;
        }

        try {
            if (currentNote != null) {
                currentNote.setTitle(title);
                currentNote.setContent(plainContent);
                currentNote.setHtmlContent(htmlContent);
                boolean updated = dbManager.updateNote(currentNote, currentUserId);
                if (updated) {
                    statusLabel.setText("Saved");
                    updateLastSavedLabel(LocalDateTime.now());
                    showSuccessAlert("Success", "Note updated successfully!");
                    navigateToHomePage(event);
                } else {
                    showAlert("Error", "Failed to update note!");
                }
            } else {
                NoteModel newNote = new NoteModel();
                newNote.setUserId(currentUserId);
                newNote.setTitle(title);
                newNote.setContent(plainContent);
                newNote.setHtmlContent(htmlContent);
                int noteId = dbManager.saveNote(newNote);
                if (noteId > 0) {
                    currentNote = newNote;
                    statusLabel.setText("Saved");
                    updateLastSavedLabel(LocalDateTime.now());
                    showSuccessAlert("Success", "Note saved successfully!");
                    navigateToHomePage(event);
                } else {
                    showAlert("Error", "Failed to save note! Check logs or database for details.");
                }
            }
        } catch (Exception e) {
            showAlert("Error", "Failed to save note: " + e.getMessage());
        }
    }
    @FXML
    private void onBack(ActionEvent event) {
        if (statusLabel.getText().equals("Modified")) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Unsaved Changes");
            alert.setHeaderText("You have unsaved changes!");
            alert.setContentText("Do you want to save before going back?");
            ButtonType saveButton = new ButtonType("Save");
            ButtonType discardButton = new ButtonType("Discard");
            ButtonType cancelButton = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
            alert.getButtonTypes().setAll(saveButton, discardButton, cancelButton);
            alert.showAndWait().ifPresent(response -> {
                if (response == saveButton) {
                    onSave(event);
                    navigateToHomePage(event);
                } else if (response == discardButton) {
                    navigateToHomePage(event);
                }
            });
        } else {
            navigateToHomePage(event);
        }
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
    private String extractPlainText(String html) {
        if (html == null || html.isEmpty()) {
            return "";
        }
        String plain = html.replaceAll("<[^>]*>", "");
        plain = plain.replace("&nbsp;", " ")
                    .replace("&lt;", "<")
                    .replace("&gt;", ">")
                    .replace("&amp;", "&")
                    .replace("&quot;", "\"");
        return plain.trim();
    }
    private void updateLastSavedLabel(LocalDateTime dateTime) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm:ss");
        lastSavedLabel.setText("Last saved: " + dateTime.format(formatter));
    }
    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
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