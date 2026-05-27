package itc.healthtrackapp.controller;

import itc.healthtrackapp.service.AuthSession;
import itc.healthtrackapp.service.FirebaseAuthService;
import itc.healthtrackapp.service.UserService;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class LoginController {
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;

    private final FirebaseAuthService authService = new FirebaseAuthService();
    private final UserService userService = new UserService();

    @FXML
    private void onLogin() {
        hideError();
        String email = emailField.getText().trim();
        String password = passwordField.getText();
        if (email.isBlank() || password.isBlank()) {
            showError("Escribe tu correo y contrasena.");
            return;
        }
        loginButton.setDisable(true);
        loginButton.setText("Entrando...");
        Fx.runAsync(() -> {
            AuthSession session = authService.signIn(email, password);
            userService.findCurrentProfile(session).ifPresentOrElse(session::setProfile, () -> {
                throw new IllegalStateException("Tu cuenta existe, pero aun no tiene perfil en HealthTrack.");
            });
            AuthSession.setCurrent(session);
            return session;
        }, session -> AppNavigator.setRoot("main-view.fxml"), this::handleError);
    }

    @FXML
    private void onGoToRegister() {
        AppNavigator.setRoot("register-view.fxml");
    }

    private void handleError(Throwable error) {
        loginButton.setDisable(false);
        loginButton.setText("Entrar");
        showError(error.getMessage() == null ? "No se pudo iniciar sesion." : error.getMessage());
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
