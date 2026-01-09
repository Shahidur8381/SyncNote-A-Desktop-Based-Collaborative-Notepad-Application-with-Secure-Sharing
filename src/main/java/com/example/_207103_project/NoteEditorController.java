package com.example._207103_project;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.web.HTMLEditor;
import javafx.stage.Stage;
import javafx.geometry.Insets;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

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
    private ComboBox<String> categoryComboBox;
    @FXML
    private ToggleButton pinToggleBtn;
    @FXML
    private Button colorPickerBtn;
    @FXML
    private Circle colorIndicator;

    private DatabaseManager dbManager;
    private NoteModel currentNote;
    private SessionManager sessionManager;
    private String selectedColor = "#FFFFFF";

    // Predefined color options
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
        contentEditor.setHtmlText("");
        titleField.textProperty().addListener((obs, oldVal, newVal) -> statusLabel.setText("Modified"));

        // Initialize category combo box
        if (categoryComboBox != null) {
            loadCategories();
        }

        // Initialize pin toggle
        if (pinToggleBtn != null) {
            pinToggleBtn.setSelected(false);
            updatePinButtonStyle();
            pinToggleBtn.selectedProperty().addListener((obs, oldVal, newVal) -> {
                updatePinButtonStyle();
                statusLabel.setText("Modified");
            });
        }

        // Initialize color indicator
        if (colorIndicator != null) {
            colorIndicator.setFill(Color.web(selectedColor));
            colorIndicator.setStroke(Color.web("#ccc"));
        }
    }

    private void loadCategories() {
        List<String> categories = dbManager.getCategoriesForUser(sessionManager.getCurrentUserId());
        categories.remove("All Categories"); // Remove filter option
        categoryComboBox.setItems(FXCollections.observableArrayList(categories));
        categoryComboBox.setValue("General");
        
        categoryComboBox.valueProperty().addListener((obs, oldVal, newVal) -> {
            statusLabel.setText("Modified");
        });
    }

    private void updatePinButtonStyle() {
        if (pinToggleBtn.isSelected()) {
            pinToggleBtn.setText("Pinned");
            pinToggleBtn.setStyle("-fx-background-color: #ffc107; -fx-text-fill: #333; " +
                                 "-fx-font-size: 12px; -fx-padding: 8 15; -fx-cursor: hand; " +
                                 "-fx-background-radius: 20; -fx-font-weight: bold;");
        } else {
            pinToggleBtn.setText("Pin");
            pinToggleBtn.setStyle("-fx-background-color: #e0e0e0; -fx-text-fill: #666; " +
                                 "-fx-font-size: 12px; -fx-padding: 8 15; -fx-cursor: hand; " +
                                 "-fx-background-radius: 20;");
        }
    }

    public void setNoteToEdit(NoteModel note) {
        this.currentNote = note;
        titleField.setText(note.getTitle());
        contentEditor.setHtmlText(note.getHtmlContent());
        statusLabel.setText("Loaded");
        updateLastSavedLabel(note.getUpdatedAt());

        // Set category
        if (categoryComboBox != null && note.getCategory() != null) {
            categoryComboBox.setValue(note.getCategory());
        }

        // Set pin status
        if (pinToggleBtn != null) {
            pinToggleBtn.setSelected(note.isPinned());
            updatePinButtonStyle();
        }

        // Set color
        selectedColor = note.getColorLabel() != null ? note.getColorLabel() : "#FFFFFF";
        if (colorIndicator != null) {
            colorIndicator.setFill(Color.web(selectedColor));
        }
    }

    @FXML
    private void onPickColor(ActionEvent event) {
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Choose Note Color");
        dialog.setHeaderText("Select a color for this note");

        ButtonType selectButton = new ButtonType("Select", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(selectButton, ButtonType.CANCEL);

        GridPane colorGrid = new GridPane();
        colorGrid.setHgap(8);
        colorGrid.setVgap(8);
        colorGrid.setPadding(new Insets(15));

        ToggleGroup colorGroup = new ToggleGroup();

        int col = 0, row = 0;
        for (String color : NOTE_COLORS) {
            ToggleButton colorBtn = new ToggleButton();
            colorBtn.setToggleGroup(colorGroup);
            colorBtn.setUserData(color);
            colorBtn.setPrefSize(35, 35);
            colorBtn.setStyle("-fx-background-color: " + color + "; " +
                            "-fx-border-color: #ccc; -fx-border-width: 2; -fx-border-radius: 5; " +
                            "-fx-background-radius: 5; -fx-cursor: hand;");
            
            if (color.equals(selectedColor)) {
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
            selectedColor = color;
            if (colorIndicator != null) {
                colorIndicator.setFill(Color.web(selectedColor));
            }
            statusLabel.setText("Modified");
        });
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
            NotificationManager.showError("Warning", "Note content is empty!");
            return;
        }

        int currentUserId = sessionManager.getCurrentUserId();

        if (currentUserId <= 0) {
            NotificationManager.showError("Error", "You must be logged in to save notes.");
            return;
        }

        // Get category and pin status
        String category = categoryComboBox != null ? categoryComboBox.getValue() : "General";
        boolean isPinned = pinToggleBtn != null && pinToggleBtn.isSelected();

        try {
            if (currentNote != null) {
                currentNote.setTitle(title);
                currentNote.setContent(plainContent);
                currentNote.setHtmlContent(htmlContent);
                currentNote.setCategory(category);
                currentNote.setPinned(isPinned);
                currentNote.setColorLabel(selectedColor);
                
                boolean updated = dbManager.updateNote(currentNote, currentUserId);
                if (updated) {
                    statusLabel.setText("Saved");
                    updateLastSavedLabel(LocalDateTime.now());
                    NotificationManager.showSuccess("Success", "Note updated successfully!");
                    navigateToHomePage(event);
                } else {
                    NotificationManager.showError("Error", "Failed to update note!");
                }
            } else {
                NoteModel newNote = new NoteModel();
                newNote.setUserId(currentUserId);
                newNote.setTitle(title);
                newNote.setContent(plainContent);
                newNote.setHtmlContent(htmlContent);
                newNote.setCategory(category);
                newNote.setPinned(isPinned);
                newNote.setColorLabel(selectedColor);
                
                int noteId = dbManager.saveNote(newNote);
                if (noteId > 0) {
                    currentNote = newNote;
                    statusLabel.setText("Saved");
                    updateLastSavedLabel(LocalDateTime.now());
                    NotificationManager.showSuccess("Success", "Note saved successfully!");
                    navigateToHomePage(event);
                } else {
                    NotificationManager.showError("Error", "Failed to save note!");
                }
            }
        } catch (Exception e) {
            NotificationManager.showError("Error", "Failed to save note: " + e.getMessage());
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
            NotificationManager.showError("Error", "Failed to navigate to home page: " + e.getMessage());
        }
    }

    private String extractPlainText(String html) {
        if (html == null || html.isEmpty()) {
            return "";
        }
        return html.replaceAll("<[^>]*>", "").replace("&nbsp;", " ").trim();
    }

    private void updateLastSavedLabel(LocalDateTime dateTime) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm:ss");
        lastSavedLabel.setText("Last saved: " + dateTime.format(formatter));
    }
}
