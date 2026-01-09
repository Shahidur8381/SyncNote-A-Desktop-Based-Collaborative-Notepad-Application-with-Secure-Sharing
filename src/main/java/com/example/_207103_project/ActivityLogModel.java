package com.example._207103_project;

import java.time.LocalDateTime;

/**
 * Model class representing an activity log entry.
 * Tracks who edited what and when for note history.
 */
public class ActivityLogModel {
    private int id;
    private int noteId;
    private int userId;
    private String username;
    private String action;          // CREATE, UPDATE, DELETE, SHARE, UNSHARE, PIN, UNPIN
    private String description;     // Human-readable description of the action
    private String oldValue;        // Previous value (for updates)
    private String newValue;        // New value (for updates)
    private LocalDateTime timestamp;

    public ActivityLogModel() {
        this.timestamp = LocalDateTime.now();
    }

    public ActivityLogModel(int noteId, int userId, String username, String action, String description) {
        this.noteId = noteId;
        this.userId = userId;
        this.username = username;
        this.action = action;
        this.description = description;
        this.timestamp = LocalDateTime.now();
    }

    // Getters and Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getNoteId() {
        return noteId;
    }

    public void setNoteId(int noteId) {
        this.noteId = noteId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getOldValue() {
        return oldValue;
    }

    public void setOldValue(String oldValue) {
        this.oldValue = oldValue;
    }

    public String getNewValue() {
        return newValue;
    }

    public void setNewValue(String newValue) {
        this.newValue = newValue;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    /**
     * Get text icon based on action type
     */
    public String getActionIcon() {
        return switch (action) {
            case "CREATE" -> "[NEW]";
            case "UPDATE" -> "[EDIT]";
            case "DELETE" -> "[DEL]";
            case "SHARE" -> "[SHARE]";
            case "UNSHARE" -> "[UNSHARE]";
            case "PIN" -> "[PIN]";
            case "UNPIN" -> "[UNPIN]";
            case "COLOR_CHANGE" -> "[COLOR]";
            case "CATEGORY_CHANGE" -> "[CAT]";
            default -> "[LOG]";
        };
    }

    @Override
    public String toString() {
        return getActionIcon() + " " + description;
    }
}
