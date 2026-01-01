package com.example._207103_project;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import javafx.scene.Node;
import java.time.format.DateTimeFormatter;
import java.util.List;
public class HomePageController {
    @FXML
    private ListView<NoteModel> notesListView;
    @FXML
    private Label totalNotesLabel;
    @FXML
    private Button newNoteBtn;
    @FXML
    private Button editNoteBtn;
    @FXML
    private Button deleteNoteBtn;
    @FXML
    private Button logoutBtn;
    @FXML
    private Label welcomeLabel;
    private ObservableList<NoteModel> notesList;
    private DatabaseManager dbManager;
    private SessionManager sessionManager;
    @FXML
    public void initialize() {
        dbManager = DatabaseManager.getInstance();
        sessionManager = SessionManager.getInstance();
        if (!sessionManager.isLoggedIn()) {
            return;
        }
        if (welcomeLabel != null) {
            welcomeLabel.setText("Welcome, " + sessionManager.getCurrentUsername() + "!");
        }
        notesList = FXCollections.observableArrayList();
        notesListView.setCellFactory(param -> new ListCell<NoteModel>() {
            @Override
            protected void updateItem(NoteModel note, boolean empty) {
                super.updateItem(note, empty);
                if (empty || note == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    String title = note.getTitle().isEmpty() ? "Untitled Note" : note.getTitle();
                    String preview = note.getContent().length() > 50 ? 
                                   note.getContent().substring(0, 50) + "..." : 
                                   note.getContent();
                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm");
                    String dateStr = note.getUpdatedAt().format(formatter);
                    setText(title + "\n" + preview + "\n" + dateStr);
                    setStyle("-fx-padding: 10; -fx-border-color: #e0e0e0; -fx-border-width: 0 0 1 0;");
                }
            }
        });

        // Add double-click event handler to open note in preview mode
        notesListView.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                NoteModel selectedNote = notesListView.getSelectionModel().getSelectedItem();
                if (selectedNote != null) {
                    openNotePreview(selectedNote, event);
                }
            }
        });

        loadNotes();
    }
    private void loadNotes() {
        notesList.clear();
        int userId = sessionManager.getCurrentUserId();
        List<NoteModel> notes = dbManager.getAllNotesForUser(userId);
        notesList.addAll(notes);
        notesListView.setItems(notesList);
        totalNotesLabel.setText(String.valueOf(notes.size()));
    }
    @FXML
    private void onNewNote(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/NoteEditor.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            showAlert("Error", "Failed to open note editor: " + e.getMessage());
        }
    }
    @FXML
    private void onNewNoteBtnHover(MouseEvent event) {
        newNoteBtn.setStyle("-fx-background-color: #45a049; -fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 10 20; -fx-cursor: hand; -fx-background-radius: 5;");
    }
    @FXML
    private void onNewNoteBtnExit(MouseEvent event) {
        newNoteBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 10 20; -fx-cursor: hand; -fx-background-radius: 5;");
    }
    @FXML
    private void onEditNote(ActionEvent event) {
        NoteModel selectedNote = notesListView.getSelectionModel().getSelectedItem();
        if (selectedNote == null) {
            showAlert("No Selection", "Please select a note to edit.");
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/NoteEditor.fxml"));
            Parent root = loader.load();
            NoteEditorController controller = loader.getController();
            controller.setNoteToEdit(selectedNote);
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            showAlert("Error", "Failed to open note editor: " + e.getMessage());
        }
    }

    private void openNotePreview(NoteModel note, MouseEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/NoteViewer.fxml"));
            Parent root = loader.load();
            NoteViewerController controller = loader.getController();
            controller.setNoteToView(note);
            Stage stage = (Stage) notesListView.getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            showAlert("Error", "Failed to open note preview: " + e.getMessage());
        }
    }
    @FXML
    private void onDeleteNote(ActionEvent event) {
        NoteModel selectedNote = notesListView.getSelectionModel().getSelectedItem();
        if (selectedNote == null) {
            showAlert("No Selection", "Please select a note to delete.");
            return;
        }
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Delete Note");
        confirmAlert.setHeaderText("Are you sure you want to delete this note?");
        confirmAlert.setContentText("Note: " + selectedNote.getTitle());
        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                boolean deleted = dbManager.deleteNote(selectedNote.getId());
                if (deleted) {
                    loadNotes();
                    showSuccessAlert("Success", "Note deleted successfully!");
                } else {
                    showAlert("Error", "Failed to delete note!");
                }
            }
        });
    }
    @FXML
    private void onLogout(ActionEvent event) {
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Logout");
        confirmAlert.setHeaderText("Are you sure you want to logout?");
        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                sessionManager.logout();
                try {
                    FXMLLoader loader = new FXMLLoader(getClass().getResource("/Login.fxml"));
                    Parent root = loader.load();
                    Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
                    stage.getScene().setRoot(root);
                    stage.setTitle("SyncNote - Login");
                } catch (Exception e) {
                    showAlert("Error", "Failed to navigate to login page");
                }
            }
        });
    }
    private void showSuccessAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setContentText(content);
        alert.showAndWait();
    }
}