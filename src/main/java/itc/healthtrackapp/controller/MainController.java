package itc.healthtrackapp.controller;

import itc.healthtrackapp.model.Role;
import itc.healthtrackapp.model.UserProfile;
import itc.healthtrackapp.service.AuthSession;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import java.util.List;

public class MainController {
    @FXML private StackPane contentPane;
    @FXML private Button navHome;
    @FXML private Button navMetrics;
    @FXML private Button navMeds;
    @FXML private Button navReports;
    @FXML private Button navCommunity;
    @FXML private Button navProfile;
    @FXML private Label avatarInitials;
    @FXML private Label sidebarUserName;
    @FXML private Label sidebarUserRole;

    private List<Button> buttons;
    private Role role;

    @FXML
    private void initialize() {
        buttons = List.of(navHome, navMetrics, navMeds, navReports, navCommunity, navProfile);
        UserProfile profile = AuthSession.current().profile();
        role = profile.getRol();
        avatarInitials.setText(profile.initials());
        sidebarUserName.setText(profile.getNombre());
        sidebarUserRole.setText(role.label());
        configureByRole();
        onNavHome();
    }

    private void configureByRole() {
        if (role == Role.MEDICO) {
            navHome.setText("Pacientes");
            navMetrics.setText("Vincular");
            hide(navMeds);
            hide(navReports);
        } else if (role == Role.FAMILIAR) {
            navHome.setText("Pacientes");
            navMetrics.setText("Vincular");
            hide(navMeds);
            hide(navReports);
        } else if (role == Role.ADMIN) {
            navHome.setText("Usuarios");
            navMetrics.setText("Roles");
            hide(navMeds);
            hide(navReports);
        }
    }

    @FXML private void onNavHome() {
        if (role == Role.ADMIN) {
            load("admin-users-view.fxml", navHome);
        } else if (role == Role.MEDICO || role == Role.FAMILIAR) {
            load("linked-patients-view.fxml", navHome);
        } else {
            load("home-view.fxml", navHome);
        }
    }

    @FXML private void onNavMetrics() {
        if (role == Role.ADMIN) {
            load("admin-users-view.fxml", navMetrics);
        } else if (role == Role.MEDICO || role == Role.FAMILIAR) {
            load("linked-patients-view.fxml", navMetrics);
        } else {
            load("symptoms-view.fxml", navMetrics);
        }
    }
    @FXML private void onNavMeds() { load("medications-view.fxml", navMeds); }
    @FXML private void onNavReports() {
        if (role == Role.MEDICO || role == Role.FAMILIAR) {
            load("linked-patients-view.fxml", navReports);
        } else {
            load("reports-view.fxml", navReports);
        }
    }
    @FXML private void onNavCommunity() { load("community-view.fxml", navCommunity); }
    @FXML private void onNavProfile() { load("profile-view.fxml", navProfile); }

    @FXML
    private void onLogout() {
        AuthSession.clear();
        AppNavigator.setRoot("login-view.fxml");
    }

    private void load(String fxml, Button active) {
        buttons.forEach(button -> button.getStyleClass().remove("active"));
        if (!active.getStyleClass().contains("active")) {
            active.getStyleClass().add("active");
        }
        AppNavigator.setContent(contentPane, fxml);
    }

    private void hide(Button button) {
        button.setVisible(false);
        button.setManaged(false);
    }
}
