module com.example._207103_project {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;
    requires javafx.base;
    requires javafx.web;
    requires javafx.swing;
    requires javafx.media;
    requires java.sql;
    requires org.fxmisc.richtext;
    requires org.controlsfx.controls;
    requires jbcrypt;
    requires com.google.gson;
    opens com.example._207103_project to javafx.fxml;
    exports com.example._207103_project;
}