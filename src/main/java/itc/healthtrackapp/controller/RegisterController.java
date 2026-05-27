package itc.healthtrackapp.controller;

import itc.healthtrackapp.model.Role;
import itc.healthtrackapp.model.UserProfile;
import itc.healthtrackapp.service.AuthSession;
import itc.healthtrackapp.service.FirebaseAuthService;
import itc.healthtrackapp.service.UserService;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

public class RegisterController {
    @FXML private ToggleButton btnPaciente;
    @FXML private ToggleButton btnMedico;
    @FXML private ToggleButton btnFamiliar;
    @FXML private ToggleButton btnAdmin;
    @FXML private TextField nameField;
    @FXML private VBox patientFieldsBox;
    @FXML private TextField ageField;
    @FXML private ComboBox<String> sexCombo;
    @FXML private TextField heightField;
    @FXML private TextField cityField;
    @FXML private ComboBox<String> conditionCombo;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Label errorLabel;
    @FXML private Button registerButton;

    private final ToggleGroup roleGroup = new ToggleGroup();
    private final FirebaseAuthService authService = new FirebaseAuthService();
    private final UserService userService = new UserService();

    @FXML
    private void initialize() {
        btnPaciente.setToggleGroup(roleGroup);
        btnMedico.setToggleGroup(roleGroup);
        btnFamiliar.setToggleGroup(roleGroup);
        btnAdmin.setToggleGroup(roleGroup);
        btnPaciente.setSelected(true);
        conditionCombo.getItems().setAll("Hipertension", "Diabetes", "Obesidad", "Cardiopatia", "Otra");
        sexCombo.getItems().setAll("Femenino", "Masculino", "Otro", "Prefiero no decir");
        conditionCombo.setValue("Hipertension");
        roleGroup.selectedToggleProperty().addListener((obs, old, selected) -> updatePatientFields());
        updatePatientFields();
    }

    @FXML
    private void onRegister() {
        hideError();
        String password = passwordField.getText();
        if (nameField.getText().trim().isBlank() || emailField.getText().trim().isBlank() || password.isBlank()) {
            showError("Nombre, correo y contrasena son obligatorios.");
            return;
        }
        if (!password.equals(confirmPasswordField.getText())) {
            showError("Las contrasenas no coinciden.");
            return;
        }
        if (password.length() < 6) {
            showError("La contrasena debe tener al menos 6 caracteres.");
            return;
        }
        registerButton.setDisable(true);
        registerButton.setText("Creando...");
        Fx.runAsync(() -> {
            AuthSession session = authService.signUp(emailField.getText().trim(), password, nameField.getText().trim());
            UserProfile profile = buildProfile(session);
            userService.createProfile(session, profile);
            session.setProfile(profile);
            AuthSession.setCurrent(session);
            return session;
        }, session -> AppNavigator.setRoot("main-view.fxml"), this::handleError);
    }

    @FXML
    private void onGoToLogin() {
        AppNavigator.setRoot("login-view.fxml");
    }

    private UserProfile buildProfile(AuthSession session) {
        UserProfile profile = new UserProfile();
        profile.setUid(session.uid());
        profile.setNombre(nameField.getText().trim());
        profile.setCorreo(session.email());
        Role role = selectedRole();
        profile.setRol(role);
        profile.setCiudad(cityField.getText().trim());
        if (role == Role.PACIENTE) {
            profile.setEdad(parseInt(ageField.getText()));
            profile.setSexo(sexCombo.getValue());
            profile.setEstaturaCm(parseDouble(heightField.getText()));
            profile.setCondicion(conditionCombo.getValue());
        }
        return profile;
    }

    private void updatePatientFields() {
        boolean patient = selectedRole() == Role.PACIENTE;
        patientFieldsBox.setVisible(patient);
        patientFieldsBox.setManaged(patient);
        if (!patient) {
            ageField.clear();
            sexCombo.setValue(null);
            heightField.clear();
            conditionCombo.setValue(null);
        } else if (conditionCombo.getValue() == null) {
            conditionCombo.setValue("Hipertension");
        }
    }

    private Role selectedRole() {
        Toggle selected = roleGroup.getSelectedToggle();
        if (selected == btnMedico) return Role.MEDICO;
        if (selected == btnFamiliar) return Role.FAMILIAR;
        if (selected == btnAdmin) return Role.ADMIN;
        return Role.PACIENTE;
    }

    private Integer parseInt(String value) {
        try {
            return value == null || value.isBlank() ? null : Integer.parseInt(value.trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private Double parseDouble(String value) {
        try {
            return value == null || value.isBlank() ? null : Double.parseDouble(value.trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private void handleError(Throwable error) {
        registerButton.setDisable(false);
        registerButton.setText("Crear mi cuenta");
        showError(error.getMessage() == null ? "No se pudo crear la cuenta." : error.getMessage());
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
