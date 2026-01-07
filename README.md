# SyncNote

A comprehensive JavaFX-based note-taking application with secure authentication and collaborative features. Built as a university project demonstrating modern software engineering principles including MVC architecture, JWT authentication, and real-time collaboration.

## Overview

SyncNote is a desktop application that provides a secure platform for creating, editing, organizing, and sharing notes. The application emphasizes user experience, security, and collaborative functionality with a clean, intuitive interface.

## Features

### User Authentication & Security
- Secure user registration and login system
- JWT token-based authentication
- Password encryption with BCrypt
- Session management with auto-timeout
- Forgot password and account recovery
- Secure session persistence

### Note Management
- Create, edit, and delete notes with intuitive interface
- Auto-save functionality to prevent data loss
- Quick search and filter capabilities
- Organized note storage and retrieval
- Rich note editor with clean UI
- Real-time content synchronization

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
- Intuitive navigation and workflow

## Technologies Used

- **JavaFX 17+** - Modern UI framework for desktop applications
- **Java 11+** - Core programming language
- **FXML & CSS** - UI layout and styling
- **Maven** - Dependency management and build tool
- **JWT** - Secure token-based authentication
- **JDBC** - Database connectivity
- **BCrypt** - Password hashing

**Architecture**: MVC Pattern, Singleton Pattern, DAO Pattern

## Project Structure

```
src/main/java/com/example/_207103_project/
├── HelloApplication.java          # Main application entry point
├── LoginController.java           # Login page controller
├── RegisterController.java        # Registration controller
├── HomePageController.java        # Home page controller
├── NoteEditorController.java      # Note editing functionality
├── NoteViewerController.java      # Note viewing functionality
├── ForgotPasswordController.java  # Password recovery
├── DatabaseManager.java           # Database operations
├── SessionManager.java            # User session management
├── NotificationManager.java       # Notification handling
├── JWTUtil.java                   # JWT token utilities
├── UserModel.java                 # User data model
├── NoteModel.java                 # Note data model
└── SharedNoteModel.java           # Shared note data model

src/main/resources/
├── *.fxml                         # FXML layout files
└── styles.css                     # Application styles
```

## Prerequisites

- Java Development Kit (JDK) 11 or higher
- Maven 3.6+ (or use included Maven Wrapper)
- Database (MySQL/PostgreSQL/SQLite)

## Setup & Running

1. **Configure Database**: Update credentials in `DatabaseManager.java`
2. **Build**: `mvn clean install`
3. **Run**: `mvn javafx:run`

**Alternative (Windows)**: `mvnw.cmd clean javafx:run`

**Alternative (Linux/Mac)**: `./mvnw clean javafx:run`

## Academic Information

- **Project ID**: 2207103
- **Course**: [Your Course Name]
- **Institution**: [Your University Name]
- **Academic Year**: 2025-2026

## License

This project is submitted as part of university coursework for educational purposes.

## Author

**Student ID**: 2207103

---

*Last Updated: January 2026*
