package com.example._207103_project;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages offline caching for notes to enable offline access.
 * Uses local file storage to persist notes when offline.
 */
public class OfflineCacheManager {
    private static OfflineCacheManager instance;
    private final String CACHE_DIR;
    private final String NOTES_CACHE_FILE = "notes_cache.json";
    private final String PENDING_SYNC_FILE = "pending_sync.json";
    private final Gson gson;
    
    private ConcurrentHashMap<Integer, NoteModel> cachedNotes;
    private List<PendingOperation> pendingOperations;
    private boolean isOnline = true;

    public enum OperationType {
        CREATE, UPDATE, DELETE
    }

    public static class PendingOperation {
        public OperationType type;
        public NoteModel note;
        public LocalDateTime timestamp;
        public int noteId;

        public PendingOperation() {}

        public PendingOperation(OperationType type, NoteModel note) {
            this.type = type;
            this.note = note;
            this.noteId = note != null ? note.getId() : -1;
            this.timestamp = LocalDateTime.now();
        }

        public PendingOperation(OperationType type, int noteId) {
            this.type = type;
            this.noteId = noteId;
            this.timestamp = LocalDateTime.now();
        }
    }

    private OfflineCacheManager() {
        // Set cache directory in user's home folder
        String userHome = System.getProperty("user.home");
        CACHE_DIR = userHome + File.separator + ".syncnote" + File.separator + "cache";
        
        // Create cache directory if it doesn't exist
        try {
            Files.createDirectories(Paths.get(CACHE_DIR));
        } catch (IOException e) {
            // Silent
        }

        gson = new GsonBuilder()
                .setPrettyPrinting()
                .create();
        
        cachedNotes = new ConcurrentHashMap<>();
        pendingOperations = new ArrayList<>();
        
        loadCache();
    }

    public static OfflineCacheManager getInstance() {
        if (instance == null) {
            instance = new OfflineCacheManager();
        }
        return instance;
    }

    /**
     * Check if the application can connect to the database
     */
    public boolean checkConnection() {
        try {
            DatabaseManager.getInstance();
            isOnline = true;
            return true;
        } catch (Exception e) {
            isOnline = false;
            return false;
        }
    }

    public boolean isOnline() {
        return isOnline;
    }

    public void setOnline(boolean online) {
        this.isOnline = online;
        if (online) {
            syncPendingOperations();
        }
    }

    /**
     * Cache notes from database for offline access
     */
    public void cacheNotesForUser(int userId) {
        if (!isOnline) return;
        
        try {
            List<NoteModel> notes = DatabaseManager.getInstance().getAllNotesForUser(userId);
            for (NoteModel note : notes) {
                note.setCached(true);
                cachedNotes.put(note.getId(), note);
            }
            saveCache(userId);
        } catch (Exception e) {
            // Silent
        }
    }

    /**
     * Get notes - from cache if offline, from database if online
     */
    public List<NoteModel> getNotesForUser(int userId) {
        if (isOnline) {
            // Refresh cache when online
            cacheNotesForUser(userId);
            return DatabaseManager.getInstance().getAllNotesForUser(userId);
        } else {
            // Return cached notes when offline
            return new ArrayList<>(cachedNotes.values());
        }
    }

    /**
     * Save note - to database if online, to pending queue if offline
     */
    public int saveNote(NoteModel note) {
        if (isOnline) {
            int id = DatabaseManager.getInstance().saveNote(note);
            if (id > 0) {
                note.setId(id);
                note.setCached(true);
                cachedNotes.put(id, note);
                saveCache(note.getUserId());
            }
            return id;
        } else {
            // Assign temporary negative ID for offline notes
            int tempId = -1 * (cachedNotes.size() + 1);
            note.setId(tempId);
            note.setCached(true);
            cachedNotes.put(tempId, note);
            pendingOperations.add(new PendingOperation(OperationType.CREATE, note));
            savePendingOperations();
            saveCache(note.getUserId());
            return tempId;
        }
    }

    /**
     * Update note - to database if online, to pending queue if offline
     */
    public boolean updateNote(NoteModel note, int updatedByUserId) {
        if (isOnline) {
            boolean success = DatabaseManager.getInstance().updateNote(note, updatedByUserId);
            if (success) {
                note.setCached(true);
                cachedNotes.put(note.getId(), note);
                saveCache(note.getUserId());
            }
            return success;
        } else {
            note.setCached(true);
            cachedNotes.put(note.getId(), note);
            pendingOperations.add(new PendingOperation(OperationType.UPDATE, note));
            savePendingOperations();
            saveCache(note.getUserId());
            return true;
        }
    }

    /**
     * Delete note - from database if online, mark for deletion if offline
     */
    public boolean deleteNote(int noteId) {
        NoteModel note = cachedNotes.get(noteId);
        int userId = note != null ? note.getUserId() : -1;
        
        if (isOnline) {
            boolean success = DatabaseManager.getInstance().deleteNote(noteId);
            if (success) {
                cachedNotes.remove(noteId);
                saveCache(userId);
            }
            return success;
        } else {
            cachedNotes.remove(noteId);
            pendingOperations.add(new PendingOperation(OperationType.DELETE, noteId));
            savePendingOperations();
            saveCache(userId);
            return true;
        }
    }

    /**
     * Sync pending operations when coming back online
     */
    public void syncPendingOperations() {
        if (!isOnline || pendingOperations.isEmpty()) return;

        List<PendingOperation> synced = new ArrayList<>();
        
        for (PendingOperation op : pendingOperations) {
            try {
                switch (op.type) {
                    case CREATE:
                        if (op.note != null) {
                            int oldId = op.note.getId();
                            op.note.setId(0); // Reset ID for proper insertion
                            int newId = DatabaseManager.getInstance().saveNote(op.note);
                            if (newId > 0) {
                                // Update cache with new ID
                                cachedNotes.remove(oldId);
                                op.note.setId(newId);
                                cachedNotes.put(newId, op.note);
                                synced.add(op);
                            }
                        }
                        break;
                    case UPDATE:
                        if (op.note != null && op.note.getId() > 0) {
                            if (DatabaseManager.getInstance().updateNote(op.note, op.note.getUserId())) {
                                synced.add(op);
                            }
                        }
                        break;
                    case DELETE:
                        if (op.noteId > 0) {
                            if (DatabaseManager.getInstance().deleteNote(op.noteId)) {
                                synced.add(op);
                            }
                        }
                        synced.add(op); // Mark as synced even if note doesn't exist
                        break;
                }
            } catch (Exception e) {
                // Keep operation in pending list if sync fails
            }
        }

        pendingOperations.removeAll(synced);
        savePendingOperations();
    }

    /**
     * Get count of pending operations (for UI indicator)
     */
    public int getPendingOperationsCount() {
        return pendingOperations.size();
    }

    /**
     * Check if there are unsynchronized changes
     */
    public boolean hasUnsyncedChanges() {
        return !pendingOperations.isEmpty();
    }

    private void loadCache() {
        loadNotesCache();
        loadPendingOperations();
    }

    private void loadNotesCache() {
        Path cachePath = Paths.get(CACHE_DIR, NOTES_CACHE_FILE);
        if (Files.exists(cachePath)) {
            try (Reader reader = new FileReader(cachePath.toFile())) {
                Type type = new TypeToken<List<NoteModel>>(){}.getType();
                List<NoteModel> notes = gson.fromJson(reader, type);
                if (notes != null) {
                    for (NoteModel note : notes) {
                        cachedNotes.put(note.getId(), note);
                    }
                }
            } catch (Exception e) {
                // Silent
            }
        }
    }

    private void loadPendingOperations() {
        Path pendingPath = Paths.get(CACHE_DIR, PENDING_SYNC_FILE);
        if (Files.exists(pendingPath)) {
            try (Reader reader = new FileReader(pendingPath.toFile())) {
                Type type = new TypeToken<List<PendingOperation>>(){}.getType();
                List<PendingOperation> ops = gson.fromJson(reader, type);
                if (ops != null) {
                    pendingOperations = new ArrayList<>(ops);
                }
            } catch (Exception e) {
                // Silent
            }
        }
    }

    private void saveCache(int userId) {
        Path cachePath = Paths.get(CACHE_DIR, NOTES_CACHE_FILE);
        try (Writer writer = new FileWriter(cachePath.toFile())) {
            List<NoteModel> notes = new ArrayList<>(cachedNotes.values());
            gson.toJson(notes, writer);
        } catch (Exception e) {
            // Silent
        }
    }

    private void savePendingOperations() {
        Path pendingPath = Paths.get(CACHE_DIR, PENDING_SYNC_FILE);
        try (Writer writer = new FileWriter(pendingPath.toFile())) {
            gson.toJson(pendingOperations, writer);
        } catch (Exception e) {
            // Silent
        }
    }

    /**
     * Clear all cached data for a user (e.g., on logout)
     */
    public void clearCache() {
        cachedNotes.clear();
        pendingOperations.clear();
        
        try {
            Files.deleteIfExists(Paths.get(CACHE_DIR, NOTES_CACHE_FILE));
            Files.deleteIfExists(Paths.get(CACHE_DIR, PENDING_SYNC_FILE));
        } catch (IOException e) {
            // Silent
        }
    }
}
