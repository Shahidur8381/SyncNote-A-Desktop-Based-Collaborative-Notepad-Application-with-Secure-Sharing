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
import java.util.List;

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
    @FXML
    private Button manageAccessBtn;

    private NoteModel currentNote;
    private SharedNoteModel sharedNotePermission;
    private DatabaseManager dbManager;
    private SessionManager sessionManager;
    private boolean cameFromSharedList = false;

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
        this.cameFromSharedList = (sharedPermission != null);

        // Set title
        String title = note.getTitle().isEmpty() ? "Untitled Note" : note.getTitle();
        titleLabel.setText(title);

        // Set date information
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm");
        String createdDate = note.getCreatedAt().format(formatter);
        String updatedDate = note.getUpdatedAt().format(formatter);

        String dateInfo = "Created: " + createdDate + " | Last Updated: " + updatedDate;

        // Show who last updated the note (collaboration tracking)
        if (note.getLastUpdatedByUsername() != null && !note.getLastUpdatedByUsername().isEmpty()) {
            int currentUserId = sessionManager.getCurrentUserId();
            if (note.getLastUpdatedBy() != currentUserId) {
                dateInfo += " by " + note.getLastUpdatedByUsername();
            }
        }

        dateLabel.setText(dateInfo);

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
            // Hide manage access button for shared notes (only owner can manage)
            if (manageAccessBtn != null) {
                manageAccessBtn.setVisible(false);
                manageAccessBtn.setManaged(false);
            }
        } else {
            // Check if current user is the owner
            int currentUserId = sessionManager.getCurrentUserId();
            if (note.getUserId() != currentUserId) {
                // Not the owner and no shared permission - disable edit
                editBtn.setDisable(true);
                editBtn.setStyle("-fx-opacity: 0.5;");
                if (manageAccessBtn != null) {
                    manageAccessBtn.setVisible(false);
                    manageAccessBtn.setManaged(false);
                }
            } else {
                // Owner - show manage access button
                if (manageAccessBtn != null) {
                    manageAccessBtn.setVisible(true);
                    manageAccessBtn.setManaged(true);
                }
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
    private void onManageAccess(ActionEvent event) {
        if (currentNote == null) {
            showAlert("Error", "No note selected!");
            return;
        }

        // Check if user is the owner
        int currentUserId = sessionManager.getCurrentUserId();
        if (currentNote.getUserId() != currentUserId) {
            showAlert("Permission Denied", "Only the note owner can manage access.");
            return;
        }

        // Get list of users this note is shared with
        List<SharedNoteModel> sharedUsers = dbManager.getSharedUsersForNote(currentNote.getId());

        if (sharedUsers.isEmpty()) {
            showAlert("No Shares", "This note is not currently shared with anyone.");
            return;
        }

        // Create a dialog to show and manage shared users
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Manage Access");
        dialog.setHeaderText("Users with access to '" + currentNote.getTitle() + "'");

        ButtonType closeButtonType = new ButtonType("Close", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().add(closeButtonType);

        // Create a list view with remove buttons
        javafx.scene.layout.VBox vbox = new javafx.scene.layout.VBox(10);
        vbox.setPadding(new javafx.geometry.Insets(10));

        for (SharedNoteModel shared : sharedUsers) {
            javafx.scene.layout.HBox hbox = new javafx.scene.layout.HBox(10);
            hbox.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            hbox.setPadding(new javafx.geometry.Insets(5));
            hbox.setStyle("-fx-border-color: #ddd; -fx-border-width: 0 0 1 0;");

            Label userLabel = new Label(shared.getSharedWithUsername() + " - " + shared.getPermission().toUpperCase());
            userLabel.setStyle("-fx-font-size: 14px;");
            javafx.scene.layout.HBox.setHgrow(userLabel, javafx.scene.layout.Priority.ALWAYS);

            Button removeBtn = new Button("Remove Access");
            removeBtn.setStyle("-fx-background-color: #f44336; -fx-text-fill: white; -fx-cursor: hand; -fx-background-radius: 3;");

            int sharedWithUserId = shared.getSharedWithUserId();
            removeBtn.setOnAction(e -> {
                Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
                confirmAlert.setTitle("Remove Access");
                confirmAlert.setHeaderText("Remove access for " + shared.getSharedWithUsername() + "?");
                confirmAlert.setContentText("This user will no longer be able to access this note.");

                confirmAlert.showAndWait().ifPresent(response -> {
                    if (response == ButtonType.OK) {
                        boolean removed = dbManager.unshareNote(currentNote.getId(), sharedWithUserId);
                        if (removed) {
                            showSuccessAlert("Success", "Access removed for " + shared.getSharedWithUsername());
                            hbox.setVisible(false);
                            hbox.setManaged(false);
                        } else {
                            showAlert("Error", "Failed to remove access.");
                        }
                    }
                });
            });

            hbox.getChildren().addAll(userLabel, removeBtn);
            vbox.getChildren().add(hbox);
        }

        ScrollPane scrollPane = new ScrollPane(vbox);
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefHeight(300);
        scrollPane.setPrefWidth(400);

        dialog.getDialogPane().setContent(scrollPane);
        dialog.showAndWait();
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
        if (cameFromSharedList) {
            navigateToSharedNotesList(event);
        } else {
            navigateToHomePage(event);
        }
    }

    private void navigateToSharedNotesList(ActionEvent event) {
        try {
            // Create a custom scene to show shared notes (same as in HomePageController)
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
            javafx.collections.ObservableList<SharedNoteModel> sharedNotesList = javafx.collections.FXCollections.observableArrayList(sharedNotes);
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
            showAlert("Error", "Failed to navigate to shared notes: " + e.getMessage());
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

    public void showSharedNotesList() {
        // TODO: implement shared notes view navigation. Currently just shows a message.
        NotificationManager.showInfo("Shared Notes", "Shared notes list not implemented in viewer.");
    }
}

