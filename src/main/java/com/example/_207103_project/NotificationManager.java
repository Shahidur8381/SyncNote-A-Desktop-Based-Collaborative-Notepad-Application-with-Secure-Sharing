package com.example._207103_project;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.util.Duration;
import org.controlsfx.control.Notifications;

public class NotificationManager {

    public static void showSuccess(String title, String message) {
        showNotification(title, message, "success.png");
    }

    public static void showError(String title, String message) {
        showNotification(title, message, "error.png");
    }

    public static void showInfo(String title, String message) {
        showNotification(title, message, "info.png");
    }

    private static void showNotification(String title, String message, String iconName) {
        // In a real app, you'd load an ImageView with an icon here.
        // For simplicity, we'll proceed without a graphic.
        // Node graphic = new ImageView(new Image(NotificationManager.class.getResourceAsStream("/icons/" + iconName)));

        Notifications notificationBuilder = Notifications.create()
                .title(title)
                .text(message)
                .position(Pos.TOP_RIGHT)
                .hideAfter(Duration.seconds(5))
                .owner(null); // Set owner if you have a stage reference

        notificationBuilder.show();
    }
}

