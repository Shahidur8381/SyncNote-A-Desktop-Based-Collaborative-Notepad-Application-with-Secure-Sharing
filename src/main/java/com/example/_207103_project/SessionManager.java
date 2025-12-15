package com.example._207103_project;
public class SessionManager {
    private static SessionManager instance;
    private String currentToken;
    private int currentUserId;
    private String currentUsername;
    private SessionManager() {
    }
    public static SessionManager getInstance() {
        if (instance == null) {
            instance = new SessionManager();
        }
        return instance;
    }
    public void login(String token, int userId, String username) {
        this.currentToken = token;
        this.currentUserId = userId;
        this.currentUsername = username;
    }
    public void logout() {
        this.currentToken = null;
        this.currentUserId = -1;
        this.currentUsername = null;
    }
    public boolean isLoggedIn() {
        if (currentToken == null) {
            return false;
        }
        return !JWTUtil.isTokenExpired(currentToken);
    }
    public String getCurrentToken() {
        return currentToken;
    }
    public int getCurrentUserId() {
        return currentUserId;
    }
    public String getCurrentUsername() {
        return currentUsername;
    }
}

