package com.example._207103_project;

import java.time.LocalDateTime;

public class SharedNoteModel {
    private int id;
    private int noteId;
    private int ownerId;
    private int sharedWithUserId;
    private String permission; // "view" or "edit"
    private LocalDateTime sharedAt;

    // Additional fields for display purposes
    private String noteTitle;
    private String noteContent;
    private String ownerUsername;
    private String sharedWithUsername;

    public SharedNoteModel() {
        this.sharedAt = LocalDateTime.now();
    }

    public SharedNoteModel(int noteId, int ownerId, int sharedWithUserId, String permission) {
        this.noteId = noteId;
        this.ownerId = ownerId;
        this.sharedWithUserId = sharedWithUserId;
        this.permission = permission;
        this.sharedAt = LocalDateTime.now();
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

    public int getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(int ownerId) {
        this.ownerId = ownerId;
    }

    public int getSharedWithUserId() {
        return sharedWithUserId;
    }

    public void setSharedWithUserId(int sharedWithUserId) {
        this.sharedWithUserId = sharedWithUserId;
    }

    public String getPermission() {
        return permission;
    }

    public void setPermission(String permission) {
        this.permission = permission;
    }

    public LocalDateTime getSharedAt() {
        return sharedAt;
    }

    public void setSharedAt(LocalDateTime sharedAt) {
        this.sharedAt = sharedAt;
    }

    public String getNoteTitle() {
        return noteTitle;
    }

    public void setNoteTitle(String noteTitle) {
        this.noteTitle = noteTitle;
    }

    public String getNoteContent() {
        return noteContent;
    }

    public void setNoteContent(String noteContent) {
        this.noteContent = noteContent;
    }

    public String getOwnerUsername() {
        return ownerUsername;
    }

    public void setOwnerUsername(String ownerUsername) {
        this.ownerUsername = ownerUsername;
    }

    public String getSharedWithUsername() {
        return sharedWithUsername;
    }

    public void setSharedWithUsername(String sharedWithUsername) {
        this.sharedWithUsername = sharedWithUsername;
    }

    public boolean canEdit() {
        return "edit".equalsIgnoreCase(permission);
    }

    public boolean canView() {
        return "view".equalsIgnoreCase(permission) || "edit".equalsIgnoreCase(permission);
    }
}

