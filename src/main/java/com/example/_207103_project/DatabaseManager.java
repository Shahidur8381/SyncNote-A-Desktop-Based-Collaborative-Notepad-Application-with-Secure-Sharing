package com.example._207103_project;
import org.mindrot.jbcrypt.BCrypt;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
public class DatabaseManager {
    private static final String DB_URL = "jdbc:sqlite:syncnote_database.db";
    private static DatabaseManager instance;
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

            verifySchema(conn);

        } catch (SQLException e) {
            // initialization failed; keeping silent to avoid console prints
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
        String insertNote = "INSERT INTO notes (user_id, title, content, html_content, created_at, updated_at, last_updated_by, last_updated_by_username) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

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

            int rowsAffected = pstmt.executeUpdate();

            ResultSet rs = pstmt.getGeneratedKeys();
            if (rs.next()) {
                int noteId = rs.getInt(1);
                note.setId(noteId);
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
        List<NoteModel> noteList = new ArrayList<>();
        String query = "SELECT id, user_id, title, content, html_content, created_at, updated_at, last_updated_by, last_updated_by_username FROM notes WHERE user_id = ? ORDER BY updated_at DESC";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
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

                noteList.add(note);
            }
        } catch (SQLException e) {
            // silent
        }
        return noteList;
    }
    public NoteModel getNoteById(int id) {
        String query = "SELECT id, user_id, title, content, html_content, created_at, updated_at, last_updated_by, last_updated_by_username FROM notes WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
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

                return note;
            }
        } catch (SQLException e) {
            // silent
        }
        return null;
    }
    public boolean updateNote(NoteModel note) {
        String updateQuery = "UPDATE notes SET title = ?, content = ?, html_content = ?, updated_at = ? WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(updateQuery)) {
            pstmt.setString(1, note.getTitle());
            pstmt.setString(2, note.getContent());
            pstmt.setString(3, note.getHtmlContent());
            pstmt.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
            pstmt.setInt(5, note.getId());
            int affectedRows = pstmt.executeUpdate();
            return affectedRows > 0;
        } catch (SQLException e) {
            // silent
        }
        return false;
    }

    public boolean updateNote(NoteModel note, int updatedByUserId) {
        String updateQuery = "UPDATE notes SET title = ?, content = ?, html_content = ?, updated_at = ?, last_updated_by = ?, last_updated_by_username = ? WHERE id = ?";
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

            pstmt.setInt(7, note.getId());
            int affectedRows = pstmt.executeUpdate();
            return affectedRows > 0;
        } catch (SQLException e) {
            // silent
        }
        return false;
    }
    public boolean deleteNote(int noteId) {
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