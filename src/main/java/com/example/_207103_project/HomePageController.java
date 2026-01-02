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
    private Button shareNoteBtn;
    @FXML
    private Button sharedWithMeBtn;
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
    private void onShareNote(ActionEvent event) {
        NoteModel selectedNote = notesListView.getSelectionModel().getSelectedItem();
        if (selectedNote == null) {
            showAlert("No Selection", "Please select a note to share.");
            return;
        }

        // Create a custom dialog for sharing
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Share Note");
        dialog.setHeaderText("Share '" + selectedNote.getTitle() + "' with another user");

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
                if (targetUser.getId() == sessionManager.getCurrentUserId()) {
                    showAlert("Error", "You cannot share a note with yourself.");
                    return;
                }

                // Share the note
                boolean shared = dbManager.shareNote(selectedNote.getId(), targetUser.getId(), permission);
                if (shared) {
                    showSuccessAlert("Success", "Note shared successfully with " + username + " (" + permission + " permission)");
                } else {
                    showAlert("Error", "Failed to share note. Please try again.");
                }
            }
        });
    }

    @FXML
    private void onSharedWithMe(ActionEvent event) {
        try {
            // Create a custom scene to show shared notes
            javafx.scene.layout.VBox vbox = new javafx.scene.layout.VBox(10);
            vbox.setPadding(new javafx.geometry.Insets(20));
            vbox.setStyle("-fx-background-color: #f5f5f5;");

            // Header
            javafx.scene.layout.HBox header = new javafx.scene.layout.HBox(15);
            header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            header.setStyle("-fx-background-color: #2196F3; -fx-padding: 15;");

            Button backBtn = new Button("← Back");
            backBtn.setStyle("-fx-background-color: white; -fx-text-fill: #2196F3; -fx-font-size: 14px; -fx-padding: 8 15; -fx-cursor: hand; -fx-background-radius: 5;");
            backBtn.setOnAction(e -> {
                try {
                    FXMLLoader loader = new FXMLLoader(getClass().getResource("/HomePage.fxml"));
                    javafx.scene.Parent root = loader.load();
                    Stage stage = (Stage) ((Node) e.getSource()).getScene().getWindow();
                    stage.getScene().setRoot(root);
                } catch (Exception ex) {
                    showAlert("Error", "Failed to navigate back");
                }
            });

            Label titleLabel = new Label("Notes Shared with Me");
            titleLabel.setStyle("-fx-text-fill: white; -fx-font-size: 24px; -fx-font-weight: bold;");

            header.getChildren().addAll(backBtn, titleLabel);

            // Shared notes list
            ListView<SharedNoteModel> sharedListView = new ListView<>();
            sharedListView.setStyle("-fx-background-color: white; -fx-border-color: #ddd; -fx-border-radius: 5; -fx-background-radius: 5;");
            javafx.scene.layout.VBox.setVgrow(sharedListView, javafx.scene.layout.Priority.ALWAYS);

            sharedListView.setCellFactory(param -> new ListCell<SharedNoteModel>() {
                @Override
                protected void updateItem(SharedNoteModel sharedNote, boolean empty) {
                    super.updateItem(sharedNote, empty);
                    if (empty || sharedNote == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        String title = sharedNote.getNoteTitle() == null || sharedNote.getNoteTitle().isEmpty() ?
                                     "Untitled Note" : sharedNote.getNoteTitle();
                        String preview = sharedNote.getNoteContent() != null && sharedNote.getNoteContent().length() > 50 ?
                                       sharedNote.getNoteContent().substring(0, 50) + "..." :
                                       (sharedNote.getNoteContent() != null ? sharedNote.getNoteContent() : "");
                        String owner = "Shared by: " + sharedNote.getOwnerUsername();
                        String permission = "Permission: " + sharedNote.getPermission().toUpperCase();

                        setText(title + "\n" + preview + "\n" + owner + " | " + permission);
                        setStyle("-fx-padding: 10; -fx-border-color: #e0e0e0; -fx-border-width: 0 0 1 0;");
                    }
                }
            });

            // Load shared notes
            List<SharedNoteModel> sharedNotes = dbManager.getSharedNotesForUser(sessionManager.getCurrentUserId());
            ObservableList<SharedNoteModel> sharedNotesList = FXCollections.observableArrayList(sharedNotes);
            sharedListView.setItems(sharedNotesList);

            // Add double-click handler to open shared note
            sharedListView.setOnMouseClicked(mouseEvent -> {
                if (mouseEvent.getClickCount() == 2) {
                    SharedNoteModel selectedShared = sharedListView.getSelectionModel().getSelectedItem();
                    if (selectedShared != null) {
                        // Load the actual note
                        NoteModel note = dbManager.getNoteById(selectedShared.getNoteId());
                        if (note != null) {
                            try {
                                FXMLLoader loader = new FXMLLoader(getClass().getResource("/NoteViewer.fxml"));
                                javafx.scene.Parent root = loader.load();
                                NoteViewerController controller = loader.getController();
                                controller.setNoteToView(note, selectedShared);
                                Stage stage = (Stage) sharedListView.getScene().getWindow();
                                stage.getScene().setRoot(root);
                            } catch (Exception ex) {
                                showAlert("Error", "Failed to open shared note");
                            }
                        }
                    }
                }
            });

            Label infoLabel = new Label("Total shared notes: " + sharedNotes.size());
            infoLabel.setStyle("-fx-font-size: 14px; -fx-padding: 10;");

            vbox.getChildren().addAll(header, sharedListView, infoLabel);

            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.getScene().setRoot(vbox);

        } catch (Exception e) {
            showAlert("Error", "Failed to load shared notes: " + e.getMessage());
        }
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