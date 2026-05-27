package itc.healthtrackapp.controller;

import itc.healthtrackapp.ThemeManager;
import itc.healthtrackapp.model.CommunityPost;
import itc.healthtrackapp.model.HealthMetric;
import itc.healthtrackapp.model.Medication;
import itc.healthtrackapp.model.UserProfile;
import itc.healthtrackapp.service.AuthSession;
import itc.healthtrackapp.service.CommunityService;
import itc.healthtrackapp.service.HealthMetricService;
import itc.healthtrackapp.service.MedicationService;
import itc.healthtrackapp.service.UserService;
import javafx.fxml.FXML;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class ProfileController {
    @FXML private Label profileInitials;
    @FXML private Label profileFullName;
    @FXML private Label profileCondition;
    @FXML private Label profileEmail;
    @FXML private Label statDays;
    @FXML private Label statSymptoms;
    @FXML private Label statMeds;
    @FXML private Label statPosts;
    @FXML private VBox infoReadView;
    @FXML private VBox infoEditView;
    @FXML private Label infoName;
    @FXML private Label infoAge;
    @FXML private Label infoEmail;
    @FXML private Label infoCondition;
    @FXML private Label infoDoctor;
    @FXML private Label infoCity;
    @FXML private TextField editName;
    @FXML private TextField editAge;
    @FXML private TextField editEmail;
    @FXML private ComboBox<String> editCondition;
    @FXML private TextField editDoctor;
    @FXML private TextField editCity;
    @FXML private ComboBox<String> themeCombo;
    @FXML private ComboBox<String> langCombo;
    @FXML private Button notifToggle;

    private final UserService userService = new UserService();
    private final HealthMetricService metricService = new HealthMetricService();
    private final MedicationService medicationService = new MedicationService();
    private final CommunityService communityService = new CommunityService();

    @FXML
    private void initialize() {
        editCondition.getItems().setAll("Hipertension", "Diabetes", "Obesidad", "Cardiopatia", "Otra");
        themeCombo.getItems().setAll("Claro", "Oscuro");
        themeCombo.setValue("Claro");
        themeCombo.setOnAction(e -> ThemeManager.setTheme(AppNavigator.scene(),
                "Oscuro".equals(themeCombo.getValue()) ? ThemeManager.Theme.DARK : ThemeManager.Theme.LIGHT));
        langCombo.getItems().setAll("Español");
        langCombo.setValue("Español");
        loadProfile();
    }

    @FXML private void onEditProfile() { onToggleEditInfo(); }

    @FXML
    private void onToggleEditInfo() {
        editName.setText(infoName.getText());
        editAge.setText(infoAge.getText().replace(" años", ""));
        editEmail.setText(infoEmail.getText());
        editCondition.setValue(infoCondition.getText());
        editCity.setText(infoCity.getText());
        infoReadView.setVisible(false);
        infoReadView.setManaged(false);
        infoEditView.setVisible(true);
        infoEditView.setManaged(true);
    }

    @FXML
    private void onCancelEdit() {
        infoReadView.setVisible(true);
        infoReadView.setManaged(true);
        infoEditView.setVisible(false);
        infoEditView.setManaged(false);
    }

    @FXML
    private void onSaveInfo() {
        UserProfile profile = AuthSession.current().profile();
        profile.setNombre(editName.getText().trim());
        profile.setEdad(parseInt(editAge.getText()));
        profile.setCondicion(editCondition.getValue());
        profile.setCiudad(editCity.getText().trim());
        Fx.runAsync(() -> {
            userService.updateProfile(AuthSession.current(), profile);
            return profile;
        }, updated -> {
            AuthSession.current().setProfile(updated);
            loadProfile();
            onCancelEdit();
        }, error -> infoDoctor.setText("No se pudo guardar: " + error.getMessage()));
    }

    @FXML
    private void onToggleNotifications() {
        notifToggle.setText(notifToggle.getText().startsWith("Activado") ? "Desactivado" : "Activado");
    }

    @FXML
    private void onLogout() {
        AuthSession.clear();
        AppNavigator.setRoot("login-view.fxml");
    }

    @FXML
    private void onCopyPatientCode() {
        String code = AuthSession.current().profile().getCodigoPaciente();
        if (code == null || code.isBlank()) {
            infoDoctor.setText("No aplica");
            return;
        }
        ClipboardContent content = new ClipboardContent();
        content.putString(code);
        Clipboard.getSystemClipboard().setContent(content);
        infoDoctor.setText(code + " (copiado)");
    }

    private void loadProfile() {
        UserProfile profile = AuthSession.current().profile();
        profileInitials.setText(profile.initials());
        profileFullName.setText(profile.getNombre());
        profileCondition.setText(safe(profile.getCondicion()) + " - " + (profile.getEdad() == null ? "" : profile.getEdad() + " años"));
        profileEmail.setText(profile.getCorreo());
        infoName.setText(profile.getNombre());
        infoAge.setText(profile.getEdad() == null ? "" : profile.getEdad() + " años");
        infoEmail.setText(profile.getCorreo());
        infoCondition.setText(profile.getCondicion());
        infoDoctor.setText(profile.getCodigoPaciente() == null || profile.getCodigoPaciente().isBlank() ? "No aplica" : profile.getCodigoPaciente());
        infoCity.setText(profile.getCiudad());
        statDays.setText("...");
        statSymptoms.setText("...");
        statMeds.setText("...");
        statPosts.setText("...");
        loadStats(profile);
    }

    private void loadStats(UserProfile profile) {
        Fx.runAsync(() -> {
            List<HealthMetric> metrics = metricService.list(AuthSession.current());
            List<Medication> medications = medicationService.list(AuthSession.current());
            List<CommunityPost> posts = communityService.list(AuthSession.current());
            long activeMeds = medications.stream().filter(Medication::isActivo).count();
            long ownPosts = posts.stream()
                    .filter(post -> AuthSession.current().uid().equals(post.getAuthorUid()))
                    .count();
            return new ProfileStats(activeDays(profile), metrics.size(), activeMeds, ownPosts);
        }, stats -> {
            statDays.setText(String.valueOf(stats.activeDays()));
            statSymptoms.setText(String.valueOf(stats.metrics()));
            statMeds.setText(String.valueOf(stats.activeMeds()));
            statPosts.setText(String.valueOf(stats.posts()));
        }, error -> {
            statDays.setText(valueOrDash(activeDays(profile)));
            statSymptoms.setText("-");
            statMeds.setText("-");
            statPosts.setText("-");
        });
    }

    private long activeDays(UserProfile profile) {
        Instant createdAt = profile == null ? null : profile.getCreadoEn();
        if (createdAt == null) {
            return 0;
        }
        long days = ChronoUnit.DAYS.between(
                createdAt.atZone(ZoneId.systemDefault()).toLocalDate(),
                Instant.now().atZone(ZoneId.systemDefault()).toLocalDate());
        return Math.max(1, days + 1);
    }

    private String valueOrDash(long value) {
        return value <= 0 ? "-" : String.valueOf(value);
    }

    private Integer parseInt(String value) {
        try {
            return value == null || value.isBlank() ? null : Integer.parseInt(value.trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private String safe(String text) {
        return text == null ? "" : text;
    }

    private record ProfileStats(long activeDays, int metrics, long activeMeds, long posts) {
    }
}
