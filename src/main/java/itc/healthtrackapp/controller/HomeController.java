package itc.healthtrackapp.controller;

import itc.healthtrackapp.model.HealthMetric;
import itc.healthtrackapp.model.UserProfile;
import itc.healthtrackapp.service.AuthSession;
import itc.healthtrackapp.service.HealthMetricService;
import itc.healthtrackapp.service.RecommendationService;
import itc.healthtrackapp.service.WeatherService;
import itc.healthtrackapp.service.WgerService;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class HomeController {
    @FXML private Label dateLabel;
    @FXML private Label greetingLabel;
    @FXML private Label statusBadge;
    @FXML private Label heartRateVal;
    @FXML private Label bpVal;
    @FXML private Label oxygenVal;
    @FXML private Label glucoseVal;
    @FXML private Label reminderMedName;
    @FXML private Label reminderTime;
    @FXML private VBox activityList;

    private final HealthMetricService metricService = new HealthMetricService();
    private final RecommendationService recommendationService = new RecommendationService();
    private final WeatherService weatherService = new WeatherService();
    private final WgerService wgerService = new WgerService();

    @FXML
    private void initialize() {
        UserProfile profile = AuthSession.current().profile();
        dateLabel.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        greetingLabel.setText(greeting() + ", " + profile.getNombre());
        reminderMedName.setText("Consejo del dia");
        reminderTime.setText(recommendationService.conditionFocus(profile));
        loadWeatherAdvice(profile);

        Fx.runAsync(() -> metricService.list(AuthSession.current()), this::loadSummary, error -> {
            statusBadge.setText("Sin datos");
            statusBadge.getStyleClass().setAll("badge-info");
        });
    }

    private void loadWeatherAdvice(UserProfile profile) {
        Fx.runAsync(() -> {
            WeatherService.WeatherInfo info = weatherService.currentForCity(profile.getCiudad());
            String exercise = wgerService.searchExercises("walking").stream()
                    .filter(text -> text != null && !text.isBlank())
                    .findFirst()
                    .orElse("caminata suave");
            return info.summary() + ". " + weatherService.activityAdvice(info) + " Wger sugiere: " + exercise + ".";
        }, advice -> {
            if (advice != null && !advice.isBlank()) {
                reminderTime.setText(advice);
            }
        }, error -> {
        });
    }

    @FXML private void onGoSymptoms() { navigate("symptoms-view.fxml"); }
    @FXML private void onGoMeds() { navigate("medications-view.fxml"); }
    @FXML private void onGoCommunity() { navigate("community-view.fxml"); }
    @FXML private void onGoReports() { navigate("reports-view.fxml"); }
    @FXML private void onSeeAllActivity() { navigate("symptoms-view.fxml"); }

    private void loadSummary(List<HealthMetric> metrics) {
        if (metrics.isEmpty()) {
            heartRateVal.setText("-");
            bpVal.setText("-");
            oxygenVal.setText("-");
            glucoseVal.setText("-");
            statusBadge.setText("Sin registros");
            statusBadge.getStyleClass().setAll("badge-info");
            renderRecentActivity(metrics);
            return;
        }
        HealthMetric latest = metrics.get(0);
        heartRateVal.setText(latest.getFrecuenciaCardiaca() == null ? "-" : latest.getFrecuenciaCardiaca().toString());
        bpVal.setText((latest.getPresionSistolica() == null ? "-" : latest.getPresionSistolica())
                + "/" + (latest.getPresionDiastolica() == null ? "-" : latest.getPresionDiastolica()));
        oxygenVal.setText(latest.getImc() == null ? "-" : String.valueOf(latest.getImc()));
        glucoseVal.setText(latest.getGlucosa() == null ? "-" : latest.getGlucosa().toString());
        statusBadge.setText(latest.getNivelAlerta().label());
        statusBadge.getStyleClass().setAll(switch (latest.getNivelAlerta()) {
            case NORMAL -> "badge-ok";
            case CUIDADO -> "badge-warn";
            case ATENCION -> "badge-err";
        });
        renderRecentActivity(metrics);
    }

    private void renderRecentActivity(List<HealthMetric> metrics) {
        activityList.getChildren().clear();
        if (metrics.isEmpty()) {
            Label empty = new Label("Aun no hay actividad. Tu primer registro aparecera aqui.");
            empty.getStyleClass().add("post-time");
            activityList.getChildren().add(empty);
            return;
        }
        metrics.stream().limit(4).forEach(metric -> activityList.getChildren().add(activityRow(metric)));
    }

    private Node activityRow(HealthMetric metric) {
        HBox row = new HBox(14);
        row.setAlignment(Pos.CENTER_LEFT);
        FontIcon icon = new FontIcon("fas-notes-medical");
        icon.setIconSize(20);
        VBox text = new VBox(2);
        Label title = new Label("Registraste metricas");
        title.getStyleClass().add("post-author");
        Label detail = new Label(activityDetail(metric));
        detail.getStyleClass().add("post-time");
        detail.setWrapText(true);
        text.getChildren().addAll(title, detail);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label time = new Label(timeAgo(metric));
        time.getStyleClass().add("post-time");
        row.getChildren().addAll(icon, text, spacer, time);
        return row;
    }

    private String activityDetail(HealthMetric metric) {
        String pressure = (metric.getPresionSistolica() == null ? "-" : metric.getPresionSistolica())
                + "/" + (metric.getPresionDiastolica() == null ? "-" : metric.getPresionDiastolica());
        String glucose = metric.getGlucosa() == null ? "-" : metric.getGlucosa().toString();
        String pulse = metric.getFrecuenciaCardiaca() == null ? "-" : metric.getFrecuenciaCardiaca().toString();
        return "PA " + pressure + " | Glucosa " + glucose + " | Pulso " + pulse;
    }

    private String timeAgo(HealthMetric metric) {
        if (metric.getFecha() == null) {
            return "Sin fecha";
        }
        Duration elapsed = Duration.between(metric.getFecha(), java.time.Instant.now());
        if (elapsed.toMinutes() < 60) {
            long minutes = Math.max(1, elapsed.toMinutes());
            return "Hace " + minutes + " min";
        }
        if (elapsed.toHours() < 24) {
            return "Hace " + elapsed.toHours() + " h";
        }
        return "Hace " + elapsed.toDays() + " d";
    }

    private String greeting() {
        int hour = LocalTime.now().getHour();
        if (hour < 12) return "Buenos dias";
        if (hour < 19) return "Buenas tardes";
        return "Buenas noches";
    }

    private void navigate(String fxml) {
        Node content = dateLabel.getScene().lookup("#contentPane");
        if (content instanceof StackPane pane) {
            AppNavigator.setContent(pane, fxml);
        }
    }
}
