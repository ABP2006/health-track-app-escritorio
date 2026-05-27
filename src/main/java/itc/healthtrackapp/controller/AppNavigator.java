package itc.healthtrackapp.controller;

import itc.healthtrackapp.HelloApplication;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;

import java.io.IOException;

public final class AppNavigator {
    private static Scene scene;

    private AppNavigator() {
    }

    public static void setScene(Scene scene) {
        AppNavigator.scene = scene;
    }

    public static Scene scene() {
        return scene;
    }

    public static void setRoot(String fxml) {
        try {
            FXMLLoader loader = new FXMLLoader(HelloApplication.class.getResource("fxml/" + fxml));
            scene.setRoot(loader.load());
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo cargar " + fxml, e);
        }
    }

    public static Node load(String fxml) {
        try {
            FXMLLoader loader = new FXMLLoader(HelloApplication.class.getResource("fxml/" + fxml));
            return loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo cargar " + fxml, e);
        }
    }

    public static void setContent(StackPane contentPane, String fxml) {
        contentPane.getChildren().setAll(load(fxml));
    }
}
