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
    private Label welcomeLabel;

    private ObservableList<NoteModel> notesList;
    private DatabaseManager dbManager;
    private SessionManager sessionManager;

    @FXML
    public void initialize() {
        dbManager = DatabaseManager.getInstance();
        sessionManager = SessionManager.getInstance();

        if (!sessionManager.isLoggedIn()) {
            // This should not happen if navigation is correct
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
            NotificationManager.showError("Error", "Failed to open note editor: " + e.getMessage());
        }
    }

    @FXML
    private void onEditNote(ActionEvent event) {
        NoteModel selectedNote = notesListView.getSelectionModel().getSelectedItem();
        if (selectedNote == null) {
            NotificationManager.showInfo("No Note Selected", "Please select a note to edit.");
            return;
        }
        openNoteEditor(selectedNote, event);
    }

    @FXML
    private void onDeleteNote(ActionEvent event) {
        NoteModel selectedNote = notesListView.getSelectionModel().getSelectedItem();
        if (selectedNote == null) {
            NotificationManager.showInfo("No Note Selected", "Please select a note to delete.");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Delete Note");
        alert.setHeaderText("Are you sure you want to delete '" + selectedNote.getTitle() + "'?");
        alert.setContentText("This action cannot be undone.");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                boolean deleted = dbManager.deleteNote(selectedNote.getId());
                if (deleted) {
                    NotificationManager.showSuccess("Note Deleted", "'" + selectedNote.getTitle() + "' was deleted successfully.");
                    loadNotes();
                } else {
                    NotificationManager.showError("Error", "Failed to delete the note.");
                }
            }
        });
    }

    @FXML
    private void onShareNote(ActionEvent event) {
        NoteModel selectedNote = notesListView.getSelectionModel().getSelectedItem();
        if (selectedNote == null) {
            NotificationManager.showInfo("No Note Selected", "Please select a note to share.");
            return;
        }
        // Logic to share note
    }

    @FXML
    private void onSharedWithMe(ActionEvent event) {
        // Logic to show shared notes
    }

    @FXML
    private void onLogout(ActionEvent event) {
        SessionManager.getInstance().logout();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/Login.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            // Handle error
        }
    }

    private void openNotePreview(NoteModel note, MouseEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/NoteViewer.fxml"));
            Parent root = loader.load();
            NoteViewerController controller = loader.getController();
            controller.setNoteToView(note);
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            NotificationManager.showError("Error", "Failed to open note preview: " + e.getMessage());
        }
    }

    private void openNoteEditor(NoteModel note, ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/NoteEditor.fxml"));
            Parent root = loader.load();
            NoteEditorController controller = loader.getController();
            controller.setNoteToEdit(note);
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            NotificationManager.showError("Error", "Failed to open note editor: " + e.getMessage());
        }
    }

    @FXML
    private void onNewNoteBtnHover(MouseEvent event) {
        // Optional: Add hover effect if needed
    }

    @FXML
    private void onNewNoteBtnExit(MouseEvent event) {
        // Optional: Remove hover effect if needed
    }
}
