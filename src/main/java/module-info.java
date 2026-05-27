module itc.healthtrackapp {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;
    requires java.desktop;
    requires java.net.http;
    requires com.google.gson;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.fontawesome5;
    requires org.apache.pdfbox;

    opens itc.healthtrackapp to javafx.fxml;
    opens itc.healthtrackapp.controller to javafx.fxml;
    opens itc.healthtrackapp.model to com.google.gson;

    exports itc.healthtrackapp;
    exports itc.healthtrackapp.controller;
    exports itc.healthtrackapp.model;
}
