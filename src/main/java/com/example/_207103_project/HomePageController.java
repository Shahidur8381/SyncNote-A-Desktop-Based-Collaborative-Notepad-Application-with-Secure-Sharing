package com.example._207103_project;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.scene.Node;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;
import javafx.geometry.Insets;
import javafx.geometry.Pos;

import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class HomePageController {
    @FXML
    private ListView<NoteModel> notesListView;
    @FXML
    private Label totalNotesLabel;
    @FXML
    private Button newNoteBtn;
    @FXML
    private Label welcomeLabel;
    @FXML
    private ComboBox<DatabaseManager.SortOption> sortComboBox;
    @FXML
    private ComboBox<String> categoryFilterComboBox;
    @FXML
    private Label offlineIndicator;

    private ObservableList<NoteModel> notesList;
    private DatabaseManager dbManager;
    private SessionManager sessionManager;
    private OfflineCacheManager cacheManager;
    private DatabaseManager.SortOption currentSortOption = DatabaseManager.SortOption.DATE_MODIFIED_DESC;
    private String currentCategoryFilter = "All Categories";

    // Predefined color options for notes
    private static final String[] NOTE_COLORS = {
        "#FFFFFF", "#FFCDD2", "#F8BBD9", "#E1BEE7", "#D1C4E9",
        "#C5CAE9", "#BBDEFB", "#B3E5FC", "#B2EBF2", "#B2DFDB",
        "#C8E6C9", "#DCEDC8", "#F0F4C3", "#FFF9C4", "#FFECB3",
        "#FFE0B2", "#FFCCBC", "#D7CCC8", "#CFD8DC"
    };

    @FXML
    public void initialize() {
        dbManager = DatabaseManager.getInstance();
        sessionManager = SessionManager.getInstance();
        cacheManager = OfflineCacheManager.getInstance();

        if (!sessionManager.isLoggedIn()) {
            return;
        }

        if (welcomeLabel != null) {
            welcomeLabel.setText("Welcome, " + sessionManager.getCurrentUsername() + "!");
        }

        // Initialize sort combo box
        if (sortComboBox != null) {
            sortComboBox.setItems(FXCollections.observableArrayList(
                DatabaseManager.SortOption.DATE_MODIFIED_DESC,
                DatabaseManager.SortOption.DATE_MODIFIED_ASC,
                DatabaseManager.SortOption.DATE_CREATED_DESC,
                DatabaseManager.SortOption.DATE_CREATED_ASC,
                DatabaseManager.SortOption.TITLE_ASC,
                DatabaseManager.SortOption.TITLE_DESC
            ));
            sortComboBox.setValue(currentSortOption);
            sortComboBox.setOnAction(e -> {
                currentSortOption = sortComboBox.getValue();
                loadNotes();
            });
        }

        // Initialize category filter combo box
        if (categoryFilterComboBox != null) {
            loadCategories();
            categoryFilterComboBox.setOnAction(e -> {
                currentCategoryFilter = categoryFilterComboBox.getValue();
                loadNotes();
            });
        }

        // Update offline indicator
        updateOfflineStatus();

        // Cache notes for offline access
        cacheManager.cacheNotesForUser(sessionManager.getCurrentUserId());

        notesList = FXCollections.observableArrayList();
        setupNotesListView();
        loadNotes();
    }

    private void setupNotesListView() {
        notesListView.setCellFactory(param -> new ListCell<NoteModel>() {
            @Override
            protected void updateItem(NoteModel note, boolean empty) {
                super.updateItem(note, empty);
                if (empty || note == null) {
                    setText(null);
                    setGraphic(null);
                    setStyle("");
                } else {
                    // Create custom cell layout
                    HBox cellContainer = new HBox(10);
                    cellContainer.setAlignment(Pos.CENTER_LEFT);
                    cellContainer.setPadding(new Insets(8, 12, 8, 12));

                    // Color indicator circle
                    Circle colorIndicator = new Circle(8);
                    colorIndicator.setFill(Color.web(note.getColorLabel() != null ? note.getColorLabel() : "#FFFFFF"));
                    colorIndicator.setStroke(Color.web("#e0e0e0"));
                    colorIndicator.setStrokeWidth(1);

                    // Pin indicator
                    Label pinLabel = new Label(note.isPinned() ? "[PIN] " : "");
                    pinLabel.setStyle("-fx-font-size: 14px;");

                    // Note content
                    VBox contentBox = new VBox(2);
                    HBox.setHgrow(contentBox, Priority.ALWAYS);

                    String title = note.getTitle().isEmpty() ? "Untitled Note" : note.getTitle();
                    Label titleLabel = new Label(pinLabel.getText() + title);
                    titleLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");

                    String preview = note.getContent().length() > 60 ? 
                                   note.getContent().substring(0, 60) + "..." : 
                                   note.getContent();
                    Label previewLabel = new Label(preview);
                    previewLabel.setStyle("-fx-text-fill: #666; -fx-font-size: 12px;");

                    HBox metaBox = new HBox(10);
                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm");
                    String dateStr = note.getUpdatedAt().format(formatter);
                    Label dateLabel = new Label(dateStr);
                    dateLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #888;");

                    Label categoryLabel = new Label(note.getCategory());
                    categoryLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #888;");

                    String updatedBy = note.getLastUpdatedByUsername() != null ? 
                                      note.getLastUpdatedByUsername() : "";
                    Label updaterLabel = new Label(updatedBy);
                    updaterLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #888;");

                    metaBox.getChildren().addAll(dateLabel, categoryLabel);
                    if (!updatedBy.isEmpty()) {
                        metaBox.getChildren().add(updaterLabel);
                    }

                    contentBox.getChildren().addAll(titleLabel, previewLabel, metaBox);
                    cellContainer.getChildren().addAll(colorIndicator, contentBox);

                    setGraphic(cellContainer);
                    setText(null);

                    // Apply background color tint based on note color
                    String bgColor = note.getColorLabel() != null ? note.getColorLabel() : "#FFFFFF";
                    setStyle("-fx-background-color: " + bgColor + "40; " +
                            "-fx-border-color: #e0e0e0; -fx-border-width: 0 0 1 0; " +
                            "-fx-border-radius: 0; -fx-background-radius: 0;");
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
    }

    private void loadCategories() {
        List<String> categories = dbManager.getCategoriesForUser(sessionManager.getCurrentUserId());
        categoryFilterComboBox.setItems(FXCollections.observableArrayList(categories));
        categoryFilterComboBox.setValue("All Categories");
    }

    private void updateOfflineStatus() {
        if (offlineIndicator != null) {
            boolean isOnline = cacheManager.isOnline();
            offlineIndicator.setText(isOnline ? "Online" : "Offline");
            offlineIndicator.setStyle("-fx-font-size: 11px; -fx-text-fill: " + (isOnline ? "#4caf50" : "#f44336") + ";");
            
            if (cacheManager.hasUnsyncedChanges()) {
                offlineIndicator.setText(offlineIndicator.getText() + " (" + cacheManager.getPendingOperationsCount() + " pending)");
            }
        }
    }

    private void loadNotes() {
        notesList.clear();
        int userId = sessionManager.getCurrentUserId();
        List<NoteModel> notes = dbManager.getAllNotesForUser(userId, currentSortOption, currentCategoryFilter);
        notesList.addAll(notes);
        notesListView.setItems(notesList);
        totalNotesLabel.setText(String.valueOf(notes.size()));
        updateOfflineStatus();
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
    private void onPinNote(ActionEvent event) {
        NoteModel selectedNote = notesListView.getSelectionModel().getSelectedItem();
        if (selectedNote == null) {
            NotificationManager.showInfo("No Note Selected", "Please select a note to pin/unpin.");
            return;
        }

        boolean success = dbManager.toggleNotePin(selectedNote.getId());
        if (success) {
            String action = selectedNote.isPinned() ? "unpinned" : "pinned";
            NotificationManager.showSuccess("Success", "Note " + action + " successfully!");
            loadNotes();
        } else {
            NotificationManager.showError("Error", "Failed to update pin status.");
        }
    }

    @FXML
    private void onChangeColor(ActionEvent event) {
        NoteModel selectedNote = notesListView.getSelectionModel().getSelectedItem();
        if (selectedNote == null) {
            NotificationManager.showInfo("No Note Selected", "Please select a note to change color.");
            return;
        }

        // Create color picker dialog
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Choose Note Color");
        dialog.setHeaderText("Select a color for '" + selectedNote.getTitle() + "'");

        ButtonType selectButton = new ButtonType("Select", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(selectButton, ButtonType.CANCEL);

        // Create color grid
        GridPane colorGrid = new GridPane();
        colorGrid.setHgap(8);
        colorGrid.setVgap(8);
        colorGrid.setPadding(new Insets(15));

        ToggleGroup colorGroup = new ToggleGroup();
        String currentColor = selectedNote.getColorLabel();

        int col = 0, row = 0;
        for (String color : NOTE_COLORS) {
            ToggleButton colorBtn = new ToggleButton();
            colorBtn.setToggleGroup(colorGroup);
            colorBtn.setUserData(color);
            colorBtn.setPrefSize(35, 35);
            colorBtn.setStyle("-fx-background-color: " + color + "; " +
                            "-fx-border-color: #ccc; -fx-border-width: 2; -fx-border-radius: 5; " +
                            "-fx-background-radius: 5; -fx-cursor: hand;");
            
            if (color.equals(currentColor)) {
                colorBtn.setSelected(true);
                colorBtn.setStyle(colorBtn.getStyle() + "-fx-border-color: #667eea;");
            }

            colorGrid.add(colorBtn, col, row);
            col++;
            if (col > 5) {
                col = 0;
                row++;
            }
        }

        dialog.getDialogPane().setContent(colorGrid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == selectButton) {
                Toggle selected = colorGroup.getSelectedToggle();
                if (selected != null) {
                    return (String) selected.getUserData();
                }
            }
            return null;
        });

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(color -> {
            boolean success = dbManager.updateNoteColor(selectedNote.getId(), color);
            if (success) {
                NotificationManager.showSuccess("Success", "Note color updated!");
                loadNotes();
            } else {
                NotificationManager.showError("Error", "Failed to update note color.");
            }
        });
    }

    @FXML
    private void onManageCategories(ActionEvent event) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Manage Categories");
        dialog.setHeaderText("Add or remove note categories");

        ButtonType closeButton = new ButtonType("Close", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().add(closeButton);

        VBox content = new VBox(10);
        content.setPadding(new Insets(15));

        // Add new category section
        HBox addBox = new HBox(10);
        addBox.setAlignment(Pos.CENTER_LEFT);
        TextField newCategoryField = new TextField();
        newCategoryField.setPromptText("New category name");
        newCategoryField.setPrefWidth(200);
        Button addBtn = new Button("Add");
        addBtn.setStyle("-fx-background-color: #4caf50; -fx-text-fill: white;");
        addBox.getChildren().addAll(new Label("New Category:"), newCategoryField, addBtn);

        // Categories list
        ListView<String> categoriesList = new ListView<>();
        List<String> categories = dbManager.getCategoriesForUser(sessionManager.getCurrentUserId());
        categories.remove("All Categories"); // Remove filter option
        categoriesList.setItems(FXCollections.observableArrayList(categories));
        categoriesList.setPrefHeight(200);

        // Delete button
        Button deleteBtn = new Button("Delete Selected");
        deleteBtn.setStyle("-fx-background-color: #f44336; -fx-text-fill: white;");

        addBtn.setOnAction(e -> {
            String name = newCategoryField.getText().trim();
            if (!name.isEmpty()) {
                if (dbManager.addCategory(sessionManager.getCurrentUserId(), name, "#667eea")) {
                    categoriesList.getItems().add(name);
                    newCategoryField.clear();
                    loadCategories();
                }
            }
        });

        deleteBtn.setOnAction(e -> {
            String selected = categoriesList.getSelectionModel().getSelectedItem();
            if (selected != null && !selected.equals("General")) {
                if (dbManager.deleteCategory(sessionManager.getCurrentUserId(), selected)) {
                    categoriesList.getItems().remove(selected);
                    loadCategories();
                    loadNotes();
                }
            } else if ("General".equals(selected)) {
                NotificationManager.showInfo("Cannot Delete", "The 'General' category cannot be deleted.");
            }
        });

        content.getChildren().addAll(addBox, new Label("Existing Categories:"), categoriesList, deleteBtn);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setPrefWidth(400);

        dialog.showAndWait();
    }

    @FXML
    private void onShareNote(ActionEvent event) {
        NoteModel selectedNote = notesListView.getSelectionModel().getSelectedItem();
        if (selectedNote == null) {
            NotificationManager.showInfo("No Note Selected", "Please select a note to share.");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Share Note");
        dialog.setHeaderText("Share '" + selectedNote.getTitle() + "'");

        ButtonType shareBtn = new ButtonType("Share", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(shareBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(10));

        TextField usernameField = new TextField();
        usernameField.setPromptText("Username");
        ComboBox<String> permissionBox = new ComboBox<>();
        permissionBox.getItems().addAll("view", "edit");
        permissionBox.setValue("view");

        grid.add(new Label("Username:"), 0, 0);
        grid.add(usernameField, 1, 0);
        grid.add(new Label("Permission:"), 0, 1);
        grid.add(permissionBox, 1, 1);

        dialog.getDialogPane().setContent(grid);
        usernameField.requestFocus();

        dialog.showAndWait().ifPresent(result -> {
            if (result == shareBtn) {
                String username = usernameField.getText().trim();
                String permission = permissionBox.getValue();

                if (username.isEmpty()) {
                    NotificationManager.showInfo("Missing username", "Please enter a username.");
                    return;
                }

                UserModel target = dbManager.getUserByUsername(username);
                if (target == null) {
                    NotificationManager.showError("User not found", "No user named '" + username + "'.");
                    return;
                }

                if (target.getId() == sessionManager.getCurrentUserId()) {
                    NotificationManager.showInfo("Cannot share", "You cannot share a note with yourself.");
                    return;
                }

                boolean shared = dbManager.shareNote(selectedNote.getId(), target.getId(), permission);
                if (shared) {
                    NotificationManager.showSuccess("Shared", "Note shared with " + username + " as " + permission + ".");
                } else {
                    NotificationManager.showError("Failed", "Could not share the note. Please try again.");
                }
            }
        });
    }

    @FXML
    private void onSharedWithMe(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/NoteViewer.fxml"));
            Parent root = loader.load();
            NoteViewerController controller = loader.getController();
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            controller.showSharedNotesList(stage);
        } catch (Exception e) {
            NotificationManager.showError("Error", "Failed to open shared notes: " + e.getMessage());
        }
    }

    @FXML
    private void onSettings(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/Settings.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (Exception e) {
            NotificationManager.showError("Error", "Failed to open settings: " + e.getMessage());
        }
    }

    @FXML
    private void onLogout(ActionEvent event) {
        // Clear cache on logout
        cacheManager.clearCache();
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
