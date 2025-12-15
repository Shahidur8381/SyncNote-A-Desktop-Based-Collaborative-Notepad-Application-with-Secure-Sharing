package com.example._207103_project;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
public class JWTUtil {
    private static final Map<String, TokenData> tokenStore = new HashMap<>();
    private static final long EXPIRATION_TIME = 86400000;
    public static String generateToken(int userId, String username) {
        String token = Base64.getEncoder().encodeToString(UUID.randomUUID().toString().getBytes());
        TokenData data = new TokenData(userId, username, System.currentTimeMillis() + EXPIRATION_TIME);
        tokenStore.put(token, data);
        return token;
    }
    public static boolean validateToken(String token) {
        if (token == null || !tokenStore.containsKey(token)) {
            return false;
        }
        TokenData data = tokenStore.get(token);
        if (data.expirationTime < System.currentTimeMillis()) {
            tokenStore.remove(token);
            return false;
        }
        return true;
    }
    public static int getUserIdFromToken(String token) {
        if (validateToken(token)) {
            return tokenStore.get(token).userId;
        }
        return -1;
    }
    public static String getUsernameFromToken(String token) {
        if (validateToken(token)) {
            return tokenStore.get(token).username;
        }
        return null;
    }
    public static boolean isTokenExpired(String token) {
        return !validateToken(token);
    }
    public static void invalidateToken(String token) {
        tokenStore.remove(token);
    }
    private static class TokenData {
        int userId;
        String username;
        long expirationTime;
        TokenData(int userId, String username, long expirationTime) {
            this.userId = userId;
            this.username = username;
            this.expirationTime = expirationTime;
        }
    }
}

