package itc.healthtrackapp;

import itc.healthtrackapp.controller.AppNavigator;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.IOException;

public class HelloApplication extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(
                HelloApplication.class.getResource("fxml/login-view.fxml")
        );

        Scene scene = new Scene(loader.load(), 1100, 720);
        AppNavigator.setScene(scene);
        ThemeManager.apply(scene);

        stage.setTitle("HealthTrack Community");
        stage.setMinWidth(900);
        stage.setMinHeight(620);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}
