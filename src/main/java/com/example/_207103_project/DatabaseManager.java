package com.example._207103_project;
import org.mindrot.jbcrypt.BCrypt;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class DatabaseManager {
    private static final String DB_URL = "jdbc:sqlite:syncnote_database.db";
    private static DatabaseManager instance;
    
    // Sorting options enum
    public enum SortOption {
        DATE_MODIFIED_DESC("Date Modified (Newest)"),
        DATE_MODIFIED_ASC("Date Modified (Oldest)"),
        DATE_CREATED_DESC("Date Created (Newest)"),
        DATE_CREATED_ASC("Date Created (Oldest)"),
        TITLE_ASC("Title (A-Z)"),
        TITLE_DESC("Title (Z-A)");

        private final String displayName;
        SortOption(String displayName) { this.displayName = displayName; }
        public String getDisplayName() { return displayName; }
        @Override public String toString() { return displayName; }
    }

    private DatabaseManager() {
        initializeDatabase();
    }
    public static DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }
    private void initializeDatabase() {
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement()) {

            stmt.execute("PRAGMA foreign_keys = ON");

            String createUsersTable = """
                CREATE TABLE IF NOT EXISTS users (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    username TEXT NOT NULL UNIQUE,
                    email TEXT NOT NULL UNIQUE,
                    password_hash TEXT NOT NULL,
                    security_question TEXT,
                    security_answer TEXT,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    last_login TIMESTAMP
                )
                """;
            stmt.execute(createUsersTable);

            // Create categories table
            String createCategoriesTable = """
                CREATE TABLE IF NOT EXISTS categories (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id INTEGER NOT NULL,
                    name TEXT NOT NULL,
                    color TEXT DEFAULT '#667eea',
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
                    UNIQUE(user_id, name)
                )
                """;
            stmt.execute(createCategoriesTable);

            // Create activity_log table
            String createActivityLogTable = """
                CREATE TABLE IF NOT EXISTS activity_log (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    note_id INTEGER,
                    user_id INTEGER NOT NULL,
                    username TEXT,
                    action TEXT NOT NULL,
                    description TEXT,
                    old_value TEXT,
                    new_value TEXT,
                    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                )
                """;
            stmt.execute(createActivityLogTable);

            try {
                ResultSet rs = stmt.executeQuery("SELECT user_id FROM notes LIMIT 1");
                rs.close();
                // notes table has user_id

                // Check if last_updated_by column exists, if not add it
                try {
                    rs = stmt.executeQuery("SELECT last_updated_by FROM notes LIMIT 1");
                    rs.close();
                } catch (SQLException e2) {
                    // Add last_updated_by column
                    stmt.execute("ALTER TABLE notes ADD COLUMN last_updated_by INTEGER");
                    stmt.execute("ALTER TABLE notes ADD COLUMN last_updated_by_username TEXT");
                }

                // Add new columns for enhanced features if they don't exist
                addColumnIfNotExists(stmt, "notes", "is_pinned", "INTEGER DEFAULT 0");
                addColumnIfNotExists(stmt, "notes", "color_label", "TEXT DEFAULT '#FFFFFF'");
                addColumnIfNotExists(stmt, "notes", "category", "TEXT DEFAULT 'General'");

            } catch (SQLException e) {
                // recreate notes table if missing
                stmt.execute("DROP TABLE IF EXISTS notes");
                String createNotesTable = """
                    CREATE TABLE notes (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        user_id INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        content TEXT,
                        html_content TEXT,
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        last_updated_by INTEGER,
                        last_updated_by_username TEXT,
                        is_pinned INTEGER DEFAULT 0,
                        color_label TEXT DEFAULT '#FFFFFF',
                        category TEXT DEFAULT 'General',
                        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                    )
                    """;
                stmt.execute(createNotesTable);
            }

            // Create shared_notes table
            String createSharedNotesTable = """
                CREATE TABLE IF NOT EXISTS shared_notes (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    note_id INTEGER NOT NULL,
                    owner_id INTEGER NOT NULL,
                    shared_with_user_id INTEGER NOT NULL,
                    permission TEXT NOT NULL CHECK(permission IN ('view', 'edit')),
                    shared_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (note_id) REFERENCES notes(id) ON DELETE CASCADE,
                    FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE,
                    FOREIGN KEY (shared_with_user_id) REFERENCES users(id) ON DELETE CASCADE,
                    UNIQUE(note_id, shared_with_user_id)
                )
                """;
            stmt.execute(createSharedNotesTable);

            // Insert default category for existing users
            insertDefaultCategories();

            verifySchema(conn);

        } catch (SQLException e) {
            // initialization failed; keeping silent to avoid console prints
        }
    }

    private void addColumnIfNotExists(Statement stmt, String table, String column, String definition) {
        try {
            stmt.executeQuery("SELECT " + column + " FROM " + table + " LIMIT 1").close();
        } catch (SQLException e) {
            try {
                stmt.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
            } catch (SQLException ex) {
                // Column might already exist or other error
            }
        }
    }

    private void insertDefaultCategories() {
        String query = "SELECT DISTINCT user_id FROM users WHERE id NOT IN (SELECT DISTINCT user_id FROM categories)";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                int userId = rs.getInt("user_id");
                addCategory(userId, "General", "#667eea");
                addCategory(userId, "Work", "#ef5350");
                addCategory(userId, "Personal", "#66bb6a");
                addCategory(userId, "Ideas", "#ffa726");
            }
        } catch (SQLException e) {
            // Silent
        }
    }

    private void verifySchema(Connection conn) {
        try {
            DatabaseMetaData metaData = conn.getMetaData();

            ResultSet columns = metaData.getColumns(null, null, "notes", null);
            while (columns.next()) {
                // no-op; removed printing
            }

            try (Statement stmt = conn.createStatement()) {
                ResultSet rs = stmt.executeQuery("SELECT COUNT(*) as count FROM notes");
                if (rs.next()) {
                    // no-op
                }

                rs = stmt.executeQuery("SELECT COUNT(*) as count FROM users");
                if (rs.next()) {
                    // no-op
                }
            }

        } catch (SQLException e) {
            // ignore schema verification errors silently
        }
    }
    public int registerUser(String username, String email, String password, String securityQuestion, String securityAnswer) {
        if (username == null || username.trim().isEmpty() ||
            email == null || email.trim().isEmpty() ||
            password == null || password.trim().isEmpty() ||
            securityQuestion == null || securityQuestion.trim().isEmpty() ||
            securityAnswer == null || securityAnswer.trim().isEmpty()) {
            return -1;
        }
        String hashedPassword = BCrypt.hashpw(password, BCrypt.gensalt());
        String hashedAnswer = BCrypt.hashpw(securityAnswer.toLowerCase().trim(), BCrypt.gensalt());
        String insertUser = "INSERT INTO users (username, email, password_hash, security_question, security_answer, created_at) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(insertUser, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, username.trim());
            pstmt.setString(2, email.trim());
            pstmt.setString(3, hashedPassword);
            pstmt.setString(4, securityQuestion.trim());
            pstmt.setString(5, hashedAnswer);
            pstmt.setTimestamp(6, Timestamp.valueOf(LocalDateTime.now()));
            pstmt.executeUpdate();
            ResultSet rs = pstmt.getGeneratedKeys();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            // silent on SQL errors
        }
        return -1;
    }
    public UserModel authenticateUser(String username, String password) {
        String query = "SELECT id, username, email, password_hash, created_at, last_login FROM users WHERE username = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                String storedHash = rs.getString("password_hash");
                if (BCrypt.checkpw(password, storedHash)) {
                    UserModel user = new UserModel();
                    user.setId(rs.getInt("id"));
                    user.setUsername(rs.getString("username"));
                    user.setEmail(rs.getString("email"));
                    user.setPasswordHash(storedHash);
                    Timestamp createdTs = rs.getTimestamp("created_at");
                    Timestamp lastLoginTs = rs.getTimestamp("last_login");
                    if (createdTs != null) {
                        user.setCreatedAt(createdTs.toLocalDateTime());
                    }
                    if (lastLoginTs != null) {
                        user.setLastLogin(lastLoginTs.toLocalDateTime());
                    }
                    updateLastLogin(user.getId());
                    return user;
                }
            }
        } catch (SQLException e) {
            // silent
        }
        return null;
    }
    public UserModel getUserById(int userId) {
        String query = "SELECT id, username, email, password_hash, created_at, last_login FROM users WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                UserModel user = new UserModel();
                user.setId(rs.getInt("id"));
                user.setUsername(rs.getString("username"));
                user.setEmail(rs.getString("email"));
                user.setPasswordHash(rs.getString("password_hash"));
                Timestamp createdTs = rs.getTimestamp("created_at");
                Timestamp lastLoginTs = rs.getTimestamp("last_login");
                if (createdTs != null) {
                    user.setCreatedAt(createdTs.toLocalDateTime());
                }
                if (lastLoginTs != null) {
                    user.setLastLogin(lastLoginTs.toLocalDateTime());
                }
                return user;
            }
        } catch (SQLException e) {
            // silent
        }
        return null;
    }
    private void updateLastLogin(int userId) {
        String updateQuery = "UPDATE users SET last_login = ? WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(updateQuery)) {
            pstmt.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            pstmt.setInt(2, userId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            // silent
        }
    }
    public boolean isUsernameExists(String username) {
        String query = "SELECT COUNT(*) FROM users WHERE username = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            // silent
        }
        return false;
    }
    public boolean isEmailExists(String email) {
        String query = "SELECT COUNT(*) FROM users WHERE email = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, email);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            // silent
        }
        return false;
    }
    public int saveNote(NoteModel note) {
        // debug prints removed
        String insertNote = "INSERT INTO notes (user_id, title, content, html_content, created_at, updated_at, last_updated_by, last_updated_by_username, is_pinned, color_label, category) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(insertNote, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setInt(1, note.getUserId());
            pstmt.setString(2, note.getTitle());
            pstmt.setString(3, note.getContent());
            pstmt.setString(4, note.getHtmlContent());
            pstmt.setTimestamp(5, Timestamp.valueOf(note.getCreatedAt()));
            pstmt.setTimestamp(6, Timestamp.valueOf(note.getUpdatedAt()));
            pstmt.setInt(7, note.getUserId());

            // Get username for the creator
            UserModel user = getUserById(note.getUserId());
            pstmt.setString(8, user != null ? user.getUsername() : null);
            pstmt.setInt(9, note.isPinned() ? 1 : 0);
            pstmt.setString(10, note.getColorLabel());
            pstmt.setString(11, note.getCategory());

            int rowsAffected = pstmt.executeUpdate();

            ResultSet rs = pstmt.getGeneratedKeys();
            if (rs.next()) {
                int noteId = rs.getInt(1);
                note.setId(noteId);
                
                // Log activity
                logActivity(noteId, note.getUserId(), user != null ? user.getUsername() : "Unknown", 
                           "CREATE", "Created note: " + note.getTitle());
                
                return noteId;
            } else {
                // no generated key
            }
        } catch (SQLException e) {
            // silent on SQL errors
        } catch (Exception e) {
            // silent
        }
        return -1;
    }
    public List<NoteModel> getAllNotes() {
        return getAllNotesForUser(-1);
    }
    public List<NoteModel> getAllNotesForUser(int userId) {
        return getAllNotesForUser(userId, SortOption.DATE_MODIFIED_DESC, null);
    }

    public List<NoteModel> getAllNotesForUser(int userId, SortOption sortOption, String categoryFilter) {
        List<NoteModel> noteList = new ArrayList<>();
        
        String orderBy = switch (sortOption) {
            case DATE_MODIFIED_DESC -> "updated_at DESC";
            case DATE_MODIFIED_ASC -> "updated_at ASC";
            case DATE_CREATED_DESC -> "created_at DESC";
            case DATE_CREATED_ASC -> "created_at ASC";
            case TITLE_ASC -> "title COLLATE NOCASE ASC";
            case TITLE_DESC -> "title COLLATE NOCASE DESC";
        };

        String query = "SELECT id, user_id, title, content, html_content, created_at, updated_at, " +
                      "last_updated_by, last_updated_by_username, is_pinned, color_label, category " +
                      "FROM notes WHERE user_id = ?";
        
        if (categoryFilter != null && !categoryFilter.equals("All Categories")) {
            query += " AND category = ?";
        }
        
        // Pinned notes first, then sort by selected option
        query += " ORDER BY is_pinned DESC, " + orderBy;

        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, userId);
            if (categoryFilter != null && !categoryFilter.equals("All Categories")) {
                pstmt.setString(2, categoryFilter);
            }
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                NoteModel note = extractNoteFromResultSet(rs);
                noteList.add(note);
            }
        } catch (SQLException e) {
            // silent
        }
        return noteList;
    }

    private NoteModel extractNoteFromResultSet(ResultSet rs) throws SQLException {
        NoteModel note = new NoteModel();
        note.setId(rs.getInt("id"));
        note.setUserId(rs.getInt("user_id"));
        note.setTitle(rs.getString("title"));
        note.setContent(rs.getString("content"));
        note.setHtmlContent(rs.getString("html_content"));

        Timestamp createdTs = rs.getTimestamp("created_at");
        Timestamp updatedTs = rs.getTimestamp("updated_at");
        if (createdTs != null) {
            note.setCreatedAt(createdTs.toLocalDateTime());
        }
        if (updatedTs != null) {
            note.setUpdatedAt(updatedTs.toLocalDateTime());
        }

        note.setLastUpdatedBy(rs.getInt("last_updated_by"));
        note.setLastUpdatedByUsername(rs.getString("last_updated_by_username"));
        note.setPinned(rs.getInt("is_pinned") == 1);
        note.setColorLabel(rs.getString("color_label"));
        note.setCategory(rs.getString("category"));

        return note;
    }
    public NoteModel getNoteById(int id) {
        String query = "SELECT id, user_id, title, content, html_content, created_at, updated_at, last_updated_by, last_updated_by_username, is_pinned, color_label, category FROM notes WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return extractNoteFromResultSet(rs);
            }
        } catch (SQLException e) {
            // silent
        }
        return null;
    }
    public boolean updateNote(NoteModel note) {
        String updateQuery = "UPDATE notes SET title = ?, content = ?, html_content = ?, updated_at = ?, is_pinned = ?, color_label = ?, category = ? WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(updateQuery)) {
            pstmt.setString(1, note.getTitle());
            pstmt.setString(2, note.getContent());
            pstmt.setString(3, note.getHtmlContent());
            pstmt.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
            pstmt.setInt(5, note.isPinned() ? 1 : 0);
            pstmt.setString(6, note.getColorLabel());
            pstmt.setString(7, note.getCategory());
            pstmt.setInt(8, note.getId());
            int affectedRows = pstmt.executeUpdate();
            return affectedRows > 0;
        } catch (SQLException e) {
            // silent
        }
        return false;
    }

    public boolean updateNote(NoteModel note, int updatedByUserId) {
        String updateQuery = "UPDATE notes SET title = ?, content = ?, html_content = ?, updated_at = ?, last_updated_by = ?, last_updated_by_username = ?, is_pinned = ?, color_label = ?, category = ? WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(updateQuery)) {
            pstmt.setString(1, note.getTitle());
            pstmt.setString(2, note.getContent());
            pstmt.setString(3, note.getHtmlContent());
            pstmt.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
            pstmt.setInt(5, updatedByUserId);

            // Get username for the updater
            UserModel user = getUserById(updatedByUserId);
            pstmt.setString(6, user != null ? user.getUsername() : null);
            pstmt.setInt(7, note.isPinned() ? 1 : 0);
            pstmt.setString(8, note.getColorLabel());
            pstmt.setString(9, note.getCategory());
            pstmt.setInt(10, note.getId());
            int affectedRows = pstmt.executeUpdate();
            
            if (affectedRows > 0) {
                // Log activity
                logActivity(note.getId(), updatedByUserId, user != null ? user.getUsername() : "Unknown",
                           "UPDATE", "Updated note: " + note.getTitle());
            }
            
            return affectedRows > 0;
        } catch (SQLException e) {
            // silent
        }
        return false;
    }
    public boolean deleteNote(int noteId) {
        // Log before deleting
        NoteModel note = getNoteById(noteId);
        if (note != null) {
            int userId = SessionManager.getInstance().getCurrentUserId();
            String username = SessionManager.getInstance().getCurrentUsername();
            logActivity(noteId, userId, username, "DELETE", "Deleted note: " + note.getTitle());
        }
        
        String deleteQuery = "DELETE FROM notes WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(deleteQuery)) {
            pstmt.setInt(1, noteId);
            int affectedRows = pstmt.executeUpdate();
            return affectedRows > 0;
        } catch (SQLException e) {
            // silent
        }
        return false;
    }

    // Pin/Unpin note
    public boolean toggleNotePin(int noteId) {
        NoteModel note = getNoteById(noteId);
        if (note == null) return false;
        
        boolean newPinState = !note.isPinned();
        String updateQuery = "UPDATE notes SET is_pinned = ?, updated_at = ? WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(updateQuery)) {
            pstmt.setInt(1, newPinState ? 1 : 0);
            pstmt.setTimestamp(2, Timestamp.valueOf(LocalDateTime.now()));
            pstmt.setInt(3, noteId);
            int affectedRows = pstmt.executeUpdate();
            
            if (affectedRows > 0) {
                int userId = SessionManager.getInstance().getCurrentUserId();
                String username = SessionManager.getInstance().getCurrentUsername();
                logActivity(noteId, userId, username, newPinState ? "PIN" : "UNPIN", 
                           (newPinState ? "Pinned" : "Unpinned") + " note: " + note.getTitle());
            }
            
            return affectedRows > 0;
        } catch (SQLException e) {
            // silent
        }
        return false;
    }

    // Update note color label
    public boolean updateNoteColor(int noteId, String colorLabel) {
        String updateQuery = "UPDATE notes SET color_label = ?, updated_at = ? WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(updateQuery)) {
            pstmt.setString(1, colorLabel);
            pstmt.setTimestamp(2, Timestamp.valueOf(LocalDateTime.now()));
            pstmt.setInt(3, noteId);
            int affectedRows = pstmt.executeUpdate();
            
            if (affectedRows > 0) {
                NoteModel note = getNoteById(noteId);
                int userId = SessionManager.getInstance().getCurrentUserId();
                String username = SessionManager.getInstance().getCurrentUsername();
                logActivity(noteId, userId, username, "COLOR_CHANGE", 
                           "Changed color of note: " + (note != null ? note.getTitle() : "Unknown"));
            }
            
            return affectedRows > 0;
        } catch (SQLException e) {
            // silent
        }
        return false;
    }

    // Update note category
    public boolean updateNoteCategory(int noteId, String category) {
        String updateQuery = "UPDATE notes SET category = ?, updated_at = ? WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(updateQuery)) {
            pstmt.setString(1, category);
            pstmt.setTimestamp(2, Timestamp.valueOf(LocalDateTime.now()));
            pstmt.setInt(3, noteId);
            int affectedRows = pstmt.executeUpdate();
            
            if (affectedRows > 0) {
                NoteModel note = getNoteById(noteId);
                int userId = SessionManager.getInstance().getCurrentUserId();
                String username = SessionManager.getInstance().getCurrentUsername();
                logActivity(noteId, userId, username, "CATEGORY_CHANGE", 
                           "Changed category of note: " + (note != null ? note.getTitle() : "Unknown") + " to " + category);
            }
            
            return affectedRows > 0;
        } catch (SQLException e) {
            // silent
        }
        return false;
    }

    // Category Management
    public boolean addCategory(int userId, String name, String color) {
        String insertQuery = "INSERT OR IGNORE INTO categories (user_id, name, color) VALUES (?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(insertQuery)) {
            pstmt.setInt(1, userId);
            pstmt.setString(2, name);
            pstmt.setString(3, color);
            int affectedRows = pstmt.executeUpdate();
            return affectedRows > 0;
        } catch (SQLException e) {
            // silent
        }
        return false;
    }

    public List<String> getCategoriesForUser(int userId) {
        List<String> categories = new ArrayList<>();
        categories.add("All Categories");  // Default filter option
        String query = "SELECT name FROM categories WHERE user_id = ? ORDER BY name";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                categories.add(rs.getString("name"));
            }
        } catch (SQLException e) {
            // silent
        }
        // Ensure General category exists
        if (!categories.contains("General")) {
            categories.add("General");
            addCategory(userId, "General", "#667eea");
        }
        return categories;
    }

    public boolean deleteCategory(int userId, String name) {
        if ("General".equals(name)) return false; // Cannot delete default category
        
        // Move notes in this category to General
        String updateNotesQuery = "UPDATE notes SET category = 'General' WHERE user_id = ? AND category = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(updateNotesQuery)) {
            pstmt.setInt(1, userId);
            pstmt.setString(2, name);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            // silent
        }
        
        String deleteQuery = "DELETE FROM categories WHERE user_id = ? AND name = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(deleteQuery)) {
            pstmt.setInt(1, userId);
            pstmt.setString(2, name);
            int affectedRows = pstmt.executeUpdate();
            return affectedRows > 0;
        } catch (SQLException e) {
            // silent
        }
        return false;
    }

    // Activity Log Methods
    public void logActivity(int noteId, int userId, String username, String action, String description) {
        String insertQuery = "INSERT INTO activity_log (note_id, user_id, username, action, description, timestamp) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(insertQuery)) {
            pstmt.setInt(1, noteId);
            pstmt.setInt(2, userId);
            pstmt.setString(3, username);
            pstmt.setString(4, action);
            pstmt.setString(5, description);
            pstmt.setTimestamp(6, Timestamp.valueOf(LocalDateTime.now()));
            pstmt.executeUpdate();
        } catch (SQLException e) {
            // silent
        }
    }

    public List<ActivityLogModel> getActivityLogForUser(int userId, int limit) {
        List<ActivityLogModel> logs = new ArrayList<>();
        String query = """
            SELECT al.id, al.note_id, al.user_id, al.username, al.action, al.description, al.old_value, al.new_value, al.timestamp
            FROM activity_log al
            INNER JOIN notes n ON al.note_id = n.id
            WHERE n.user_id = ? OR al.user_id = ?
            ORDER BY al.timestamp DESC
            LIMIT ?
            """;
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, userId);
            pstmt.setInt(3, limit);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                ActivityLogModel log = new ActivityLogModel();
                log.setId(rs.getInt("id"));
                log.setNoteId(rs.getInt("note_id"));
                log.setUserId(rs.getInt("user_id"));
                log.setUsername(rs.getString("username"));
                log.setAction(rs.getString("action"));
                log.setDescription(rs.getString("description"));
                log.setOldValue(rs.getString("old_value"));
                log.setNewValue(rs.getString("new_value"));
                Timestamp ts = rs.getTimestamp("timestamp");
                if (ts != null) {
                    log.setTimestamp(ts.toLocalDateTime());
                }
                logs.add(log);
            }
        } catch (SQLException e) {
            // silent
        }
        return logs;
    }

    public List<ActivityLogModel> getActivityLogForNote(int noteId, int limit) {
        List<ActivityLogModel> logs = new ArrayList<>();
        String query = "SELECT id, note_id, user_id, username, action, description, old_value, new_value, timestamp " +
                      "FROM activity_log WHERE note_id = ? ORDER BY timestamp DESC LIMIT ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, noteId);
            pstmt.setInt(2, limit);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                ActivityLogModel log = new ActivityLogModel();
                log.setId(rs.getInt("id"));
                log.setNoteId(rs.getInt("note_id"));
                log.setUserId(rs.getInt("user_id"));
                log.setUsername(rs.getString("username"));
                log.setAction(rs.getString("action"));
                log.setDescription(rs.getString("description"));
                log.setOldValue(rs.getString("old_value"));
                log.setNewValue(rs.getString("new_value"));
                Timestamp ts = rs.getTimestamp("timestamp");
                if (ts != null) {
                    log.setTimestamp(ts.toLocalDateTime());
                }
                logs.add(log);
            }
        } catch (SQLException e) {
            // silent
        }
        return logs;
    }

    // Change Password (from settings - requires old password verification)
    public boolean changePassword(int userId, String oldPassword, String newPassword) {
        UserModel user = getUserById(userId);
        if (user == null) return false;
        
        // Verify old password
        if (!BCrypt.checkpw(oldPassword, user.getPasswordHash())) {
            return false;
        }
        
        // Update to new password
        String hashedPassword = BCrypt.hashpw(newPassword, BCrypt.gensalt());
        String updateQuery = "UPDATE users SET password_hash = ? WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(updateQuery)) {
            pstmt.setString(1, hashedPassword);
            pstmt.setInt(2, userId);
            int affectedRows = pstmt.executeUpdate();
            return affectedRows > 0;
        } catch (SQLException e) {
            // silent
        }
        return false;
    }

    public UserModel getUserByUsername(String username) {
        String query = "SELECT id, username, email, password_hash, security_question, security_answer, created_at, last_login FROM users WHERE username = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                UserModel user = new UserModel();
                user.setId(rs.getInt("id"));
                user.setUsername(rs.getString("username"));
                user.setEmail(rs.getString("email"));
                user.setPasswordHash(rs.getString("password_hash"));
                user.setSecurityQuestion(rs.getString("security_question"));
                user.setSecurityAnswer(rs.getString("security_answer"));
                Timestamp createdTs = rs.getTimestamp("created_at");
                Timestamp lastLoginTs = rs.getTimestamp("last_login");
                if (createdTs != null) {
                    user.setCreatedAt(createdTs.toLocalDateTime());
                }
                if (lastLoginTs != null) {
                    user.setLastLogin(lastLoginTs.toLocalDateTime());
                }
                return user;
            }
        } catch (SQLException e) {
            // silent
        }
        return null;
    }

    public boolean verifySecurityAnswer(String username, String answer) {
        UserModel user = getUserByUsername(username);
        if (user != null && user.getSecurityAnswer() != null) {
            return BCrypt.checkpw(answer.toLowerCase().trim(), user.getSecurityAnswer());
        }
        return false;
    }

    public boolean updatePassword(String username, String newPassword) {
        if (username == null || username.trim().isEmpty() ||
            newPassword == null || newPassword.trim().isEmpty()) {
            return false;
        }
        String hashedPassword = BCrypt.hashpw(newPassword, BCrypt.gensalt());
        String updateQuery = "UPDATE users SET password_hash = ? WHERE username = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(updateQuery)) {
            pstmt.setString(1, hashedPassword);
            pstmt.setString(2, username.trim());
            int affectedRows = pstmt.executeUpdate();
            return affectedRows > 0;
        } catch (SQLException e) {
            // silent
        }
        return false;
    }

    // Shared Notes Methods
    public boolean shareNote(int noteId, int sharedWithUserId, String permission) {
        // Get the note to verify owner
        NoteModel note = getNoteById(noteId);
        if (note == null) {
            return false;
        }

        String insertShare = "INSERT OR REPLACE INTO shared_notes (note_id, owner_id, shared_with_user_id, permission, shared_at) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(insertShare)) {
            pstmt.setInt(1, noteId);
            pstmt.setInt(2, note.getUserId());
            pstmt.setInt(3, sharedWithUserId);
            pstmt.setString(4, permission);
            pstmt.setTimestamp(5, Timestamp.valueOf(LocalDateTime.now()));
            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            // silent
        }
        return false;
    }

    public List<SharedNoteModel> getSharedNotesForUser(int userId) {
        List<SharedNoteModel> sharedNotes = new ArrayList<>();
        String query = """
            SELECT sn.id, sn.note_id, sn.owner_id, sn.shared_with_user_id, sn.permission, sn.shared_at,
                   n.title, n.content, u.username as owner_username
            FROM shared_notes sn
            JOIN notes n ON sn.note_id = n.id
            JOIN users u ON sn.owner_id = u.id
            WHERE sn.shared_with_user_id = ?
            ORDER BY sn.shared_at DESC
            """;

        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                SharedNoteModel sharedNote = new SharedNoteModel();
                sharedNote.setId(rs.getInt("id"));
                sharedNote.setNoteId(rs.getInt("note_id"));
                sharedNote.setOwnerId(rs.getInt("owner_id"));
                sharedNote.setSharedWithUserId(rs.getInt("shared_with_user_id"));
                sharedNote.setPermission(rs.getString("permission"));

                Timestamp sharedAtTs = rs.getTimestamp("shared_at");
                if (sharedAtTs != null) {
                    sharedNote.setSharedAt(sharedAtTs.toLocalDateTime());
                }

                sharedNote.setNoteTitle(rs.getString("title"));
                sharedNote.setNoteContent(rs.getString("content"));
                sharedNote.setOwnerUsername(rs.getString("owner_username"));

                sharedNotes.add(sharedNote);
            }
        } catch (SQLException e) {
            // silent
        }
        return sharedNotes;
    }

    public SharedNoteModel getSharedNotePermission(int noteId, int userId) {
        String query = "SELECT id, note_id, owner_id, shared_with_user_id, permission, shared_at FROM shared_notes WHERE note_id = ? AND shared_with_user_id = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, noteId);
            pstmt.setInt(2, userId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                SharedNoteModel sharedNote = new SharedNoteModel();
                sharedNote.setId(rs.getInt("id"));
                sharedNote.setNoteId(rs.getInt("note_id"));
                sharedNote.setOwnerId(rs.getInt("owner_id"));
                sharedNote.setSharedWithUserId(rs.getInt("shared_with_user_id"));
                sharedNote.setPermission(rs.getString("permission"));

                Timestamp sharedAtTs = rs.getTimestamp("shared_at");
                if (sharedAtTs != null) {
                    sharedNote.setSharedAt(sharedAtTs.toLocalDateTime());
                }

                return sharedNote;
            }
        } catch (SQLException e) {
            // silent
        }
        return null;
    }

    public boolean unshareNote(int noteId, int sharedWithUserId) {
        String deleteQuery = "DELETE FROM shared_notes WHERE note_id = ? AND shared_with_user_id = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(deleteQuery)) {
            pstmt.setInt(1, noteId);
            pstmt.setInt(2, sharedWithUserId);
            int affectedRows = pstmt.executeUpdate();
            return affectedRows > 0;
        } catch (SQLException e) {
            // silent
        }
        return false;
    }

    public List<SharedNoteModel> getSharedUsersForNote(int noteId) {
        List<SharedNoteModel> sharedUsers = new ArrayList<>();
        String query = """
            SELECT sn.id, sn.note_id, sn.owner_id, sn.shared_with_user_id, sn.permission, sn.shared_at,
                   u.username as shared_with_username
            FROM shared_notes sn
            JOIN users u ON sn.shared_with_user_id = u.id
            WHERE sn.note_id = ?
            ORDER BY sn.shared_at DESC
            """;

        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, noteId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                SharedNoteModel sharedNote = new SharedNoteModel();
                sharedNote.setId(rs.getInt("id"));
                sharedNote.setNoteId(rs.getInt("note_id"));
                sharedNote.setOwnerId(rs.getInt("owner_id"));
                sharedNote.setSharedWithUserId(rs.getInt("shared_with_user_id"));
                sharedNote.setPermission(rs.getString("permission"));
                sharedNote.setSharedWithUsername(rs.getString("shared_with_username"));

                Timestamp sharedAtTs = rs.getTimestamp("shared_at");
                if (sharedAtTs != null) {
                    sharedNote.setSharedAt(sharedAtTs.toLocalDateTime());
                }

                sharedUsers.add(sharedNote);
            }
        } catch (SQLException e) {
            // silent
        }
        return sharedUsers;
    }
}