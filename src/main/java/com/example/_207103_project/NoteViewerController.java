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
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            showSharedNotesList(stage);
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

    public void showSharedNotesList(Stage stage) {
        // Create shared notes list view programmatically
        javafx.scene.layout.VBox vbox = new javafx.scene.layout.VBox(10);
        vbox.setPadding(new javafx.geometry.Insets(20));
        vbox.setStyle("-fx-background-color: #f5f5f5;");

        // Header
        javafx.scene.layout.HBox header = new javafx.scene.layout.HBox(15);
        header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        header.setStyle("-fx-background-color: linear-gradient(to right, #667eea, #764ba2); -fx-padding: 20;");

        Button backToHomeBtn = new Button("Back to My Notes");
        backToHomeBtn.setStyle("-fx-background-color: white; -fx-text-fill: #667eea; -fx-font-size: 14px; -fx-padding: 10 20; -fx-cursor: hand; -fx-background-radius: 5; -fx-font-weight: bold;");
        backToHomeBtn.setOnAction(e -> {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/HomePage.fxml"));
                javafx.scene.Parent root = loader.load();
                Stage stg = (Stage) backToHomeBtn.getScene().getWindow();
                stg.getScene().setRoot(root);
            } catch (Exception ex) {
                NotificationManager.showError("Error", "Failed to navigate back");
            }
        });

        Label headerTitleLabel = new Label("Notes Shared with Me");
        headerTitleLabel.setStyle("-fx-text-fill: white; -fx-font-size: 28px; -fx-font-weight: bold;");

        header.getChildren().addAll(backToHomeBtn, headerTitleLabel);

        // Shared notes list
        ListView<SharedNoteModel> sharedListView = new ListView<>();
        sharedListView.setStyle("-fx-background-color: white; -fx-border-color: #ddd; -fx-border-radius: 8; -fx-background-radius: 8;");
        javafx.scene.layout.VBox.setVgrow(sharedListView, javafx.scene.layout.Priority.ALWAYS);

        sharedListView.setCellFactory(param -> new ListCell<SharedNoteModel>() {
            @Override
            protected void updateItem(SharedNoteModel sharedNote, boolean empty) {
                super.updateItem(sharedNote, empty);
                if (empty || sharedNote == null) {
                    setText(null);
                    setGraphic(null);
                    setStyle("");
                } else {
                    javafx.scene.layout.VBox cellBox = new javafx.scene.layout.VBox(5);
                    cellBox.setPadding(new javafx.geometry.Insets(10));
                    cellBox.setStyle("-fx-background-color: white; -fx-background-radius: 5;");

                    String title = sharedNote.getNoteTitle() == null || sharedNote.getNoteTitle().isEmpty() ?
                                 "Untitled Note" : sharedNote.getNoteTitle();

                    Label cellTitleLbl = new Label(title);
                    cellTitleLbl.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #333;");

                    String preview = sharedNote.getNoteContent() != null && sharedNote.getNoteContent().length() > 80 ?
                                   sharedNote.getNoteContent().substring(0, 80) + "..." :
                                   (sharedNote.getNoteContent() != null ? sharedNote.getNoteContent() : "No content");
                    preview = preview.replaceAll("<[^>]*>", ""); // Remove HTML tags

                    Label previewLbl = new Label(preview);
                    previewLbl.setStyle("-fx-font-size: 13px; -fx-text-fill: #666;");
                    previewLbl.setWrapText(true);

                    javafx.scene.layout.HBox infoBox = new javafx.scene.layout.HBox(15);
                    infoBox.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

                    Label ownerLbl = new Label("Shared by: " + sharedNote.getOwnerUsername());
                    ownerLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: #2196F3;");

                    String permColor = sharedNote.canEdit() ? "#4CAF50" : "#FF9800";
                    String permText = sharedNote.canEdit() ? "Can Edit" : "View Only";
                    Label permLbl = new Label(permText);
                    permLbl.setStyle("-fx-font-size: 11px; -fx-text-fill: white; -fx-background-color: " + permColor + "; -fx-padding: 3 8; -fx-background-radius: 10;");

                    infoBox.getChildren().addAll(ownerLbl, permLbl);
                    cellBox.getChildren().addAll(cellTitleLbl, previewLbl, infoBox);

                    setGraphic(cellBox);
                    setText(null);
                    setStyle("-fx-padding: 5; -fx-background-color: transparent;");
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
                    NoteModel note = dbManager.getNoteById(selectedShared.getNoteId());
                    if (note != null) {
                        try {
                            FXMLLoader loader = new FXMLLoader(getClass().getResource("/NoteViewer.fxml"));
                            javafx.scene.Parent root = loader.load();
                            NoteViewerController controller = loader.getController();
                            controller.setNoteToView(note, selectedShared);
                            Stage stg = (Stage) sharedListView.getScene().getWindow();
                            stg.getScene().setRoot(root);
                        } catch (Exception ex) {
                            NotificationManager.showError("Error", "Failed to open shared note");
                        }
                    }
                }
            }
        });

        // Info label
        Label infoLabel = new Label(sharedNotes.isEmpty() ?
            "No notes have been shared with you yet." :
            "Double-click on a note to view it. Total: " + sharedNotes.size() + " shared note(s)");
        infoLabel.setStyle("-fx-font-size: 13px; -fx-padding: 10; -fx-text-fill: #666;");

        vbox.getChildren().addAll(header, sharedListView, infoLabel);

        // Set the scene root
        stage.getScene().setRoot(vbox);
    }
}

