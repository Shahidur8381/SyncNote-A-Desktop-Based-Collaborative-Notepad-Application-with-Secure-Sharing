# SyncNote

A comprehensive JavaFX-based note-taking application with secure authentication, offline support, and collaborative features. Built as a university project demonstrating modern software engineering principles including MVC architecture, JWT authentication, and real-time collaboration.

## Overview

SyncNote is a cross-platform desktop application that provides a secure platform for creating, editing, organizing, and sharing notes. The application emphasizes user experience, security, and collaborative functionality with a clean, intuitive interface. Features parity with the SyncNote Android app.

## Features

### User Authentication & Security
- Secure user registration and login system
- JWT token-based authentication
- Password encryption with BCrypt
- Session management with auto-timeout
- Forgot password and account recovery
- **Change password from Settings**
- Secure session persistence

### Note Management
- Create, edit, and delete notes with intuitive interface
- Auto-save functionality to prevent data loss
- Quick search and filter capabilities
- Organized note storage and retrieval
- Rich note editor with clean UI
- Real-time content synchronization

### 📌 Pin Important Notes
- Pin your most important notes to the top of the list
- Quick toggle pin status from home page or editor
- Visual pin indicator for pinned notes

### 📁 Note Categories/Folders
- Organize notes into categories (General, Work, Personal, Ideas)
- Create custom categories
- Filter notes by category
- Assign categories when creating or editing notes

### 🎨 Note Color Labels
- Assign colors to notes for visual organization
- 19 predefined pastel colors to choose from
- Color indicator visible in note list
- Quick color change from home page

### 🔄 Note Sorting Options
- Sort by Date Modified (Newest/Oldest)
- Sort by Date Created (Newest/Oldest)
- Sort by Title (A-Z / Z-A)
- Pinned notes always appear at top

### 💾 Offline Support
- Local caching for offline access
- Automatic sync when connection restored
- Pending operations queue
- Offline indicator in UI

### 📋 Activity Log
- Track all note activities (create, edit, delete, share)
- View who edited what and when
- Activity history in Settings page
- Detailed action descriptions

### Collaborative Features
- Share notes with other registered users
- Collaborative editing capabilities
- Permission management (read-only or edit access)
- Real-time synchronization of shared content
- Notifications for shared note activities

### User Experience
- Clean and modern JavaFX interface
- Responsive design with custom CSS styling
- In-app notification system
- User profile management
- Settings page with account info
- Intuitive navigation and workflow

## Technologies Used

- **JavaFX 17+** - Modern UI framework for desktop applications
- **Java 11+** - Core programming language
- **FXML & CSS** - UI layout and styling
- **Maven** - Dependency management and build tool
- **JWT** - Secure token-based authentication
- **SQLite** - Lightweight local database
- **JDBC** - Database connectivity
- **BCrypt** - Password hashing
- **Gson** - JSON serialization for offline caching

**Architecture**: MVC Pattern, Singleton Pattern, DAO Pattern

## Project Structure

```
src/main/java/com/example/_207103_project/
├── HelloApplication.java          # Main application entry point
├── LoginController.java           # Login page controller
├── RegisterController.java        # Registration controller
├── HomePageController.java        # Home page with sorting/filtering
├── NoteEditorController.java      # Note editing with categories/colors
├── NoteViewerController.java      # Note viewing functionality
├── ForgotPasswordController.java  # Password recovery
├── SettingsController.java        # Settings & change password
├── DatabaseManager.java           # Database operations & sorting
├── SessionManager.java            # User session management
├── NotificationManager.java       # Notification handling
├── OfflineCacheManager.java       # Offline support & local caching
├── JWTUtil.java                   # JWT token utilities
├── UserModel.java                 # User data model
├── NoteModel.java                 # Note model with pin/color/category
├── SharedNoteModel.java           # Shared note data model
└── ActivityLogModel.java          # Activity tracking model

src/main/resources/
├── HomePage.fxml                  # Home page layout
├── NoteEditor.fxml                # Note editor layout
├── NoteViewer.fxml                # Note viewer layout
├── Login.fxml                     # Login page layout
├── Register.fxml                  # Registration layout
├── ForgotPassword.fxml            # Password recovery layout
├── Settings.fxml                  # Settings page layout
└── styles.css                     # Application styles
```

## Prerequisites

- Java Development Kit (JDK) 11 or higher
- Maven 3.6+ (or use included Maven Wrapper)
- SQLite (embedded, no separate installation required)

## Setup & Running

1. **Clone the repository**
2. **Build**: `mvn clean install`
3. **Run**: `mvn javafx:run`

**Alternative (Windows)**: `mvnw.cmd clean javafx:run`

**Alternative (Linux/Mac)**: `./mvnw clean javafx:run`

## Screenshots

| Home Page | Note Editor | Settings |
|:---------:|:-----------:|:--------:|
| Sort, filter, pin, color notes | Edit with categories & colors | Change password, view activity |

## New Features Changelog

### v2.0 - Desktop & Mobile Feature Parity
- ✅ Offline Support with local caching
- ✅ Note Categories/Folders
- ✅ Pin Important Notes
- ✅ Note Sorting Options (6 options)
- ✅ Note Color Labels (19 colors)
- ✅ Activity Log tracking
- ✅ Change Password from Settings
- ✅ Settings page with account info

## Academic Information

- **Project ID**: 2207103
- **Course**: [Your Course Name]
- **Institution**: [Your University Name]
- **Academic Year**: 2025-2026

## Related Projects

- **SyncNote Android** - Mobile companion app with same features

## License

This project is submitted as part of university coursework for educational purposes.

## Author

**Student ID**: 2207103

---

*Last Updated: January 2026*
