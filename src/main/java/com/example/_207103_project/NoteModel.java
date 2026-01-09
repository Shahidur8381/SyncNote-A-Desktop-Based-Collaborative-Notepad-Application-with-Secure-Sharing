package com.example._207103_project;

import java.time.LocalDateTime;

public class NoteModel {
    private int id;
    private int userId;
    private String title;
    private String content;
    private String htmlContent;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private int lastUpdatedBy;
    private String lastUpdatedByUsername;
    
    // New fields for enhanced features
    private boolean isPinned;
    private String colorLabel;  // Color hex code for visual identification
    private String category;    // Category/folder name
    private boolean isCached;   // For offline support tracking

    public NoteModel() {
        this.title = "";
        this.content = "";
        this.htmlContent = "";
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.isPinned = false;
        this.colorLabel = "#FFFFFF";  // Default white
        this.category = "General";    // Default category
        this.isCached = false;
    }

    public NoteModel(String title, String content) {
        this.title = title;
        this.content = content;
        this.htmlContent = "";
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.isPinned = false;
        this.colorLabel = "#FFFFFF";
        this.category = "General";
        this.isCached = false;
    }

    // Getters and Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
        this.updatedAt = LocalDateTime.now();
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
        this.updatedAt = LocalDateTime.now();
    }

    public String getHtmlContent() {
        return htmlContent;
    }

    public void setHtmlContent(String htmlContent) {
        this.htmlContent = htmlContent;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public int getLastUpdatedBy() {
        return lastUpdatedBy;
    }

    public void setLastUpdatedBy(int lastUpdatedBy) {
        this.lastUpdatedBy = lastUpdatedBy;
    }

    public String getLastUpdatedByUsername() {
        return lastUpdatedByUsername;
    }

    public void setLastUpdatedByUsername(String lastUpdatedByUsername) {
        this.lastUpdatedByUsername = lastUpdatedByUsername;
    }

    // New getters and setters for enhanced features
    public boolean isPinned() {
        return isPinned;
    }

    public void setPinned(boolean pinned) {
        isPinned = pinned;
    }

    public String getColorLabel() {
        return colorLabel;
    }

    public void setColorLabel(String colorLabel) {
        this.colorLabel = colorLabel;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public boolean isCached() {
        return isCached;
    }

    public void setCached(boolean cached) {
        isCached = cached;
    }

    @Override
    public String toString() {
        return title != null && !title.isEmpty() ? title : "Untitled Note";
    }
}
