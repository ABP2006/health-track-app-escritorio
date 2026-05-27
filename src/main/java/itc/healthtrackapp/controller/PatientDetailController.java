package itc.healthtrackapp.controller;

import itc.healthtrackapp.model.HealthMetric;
import itc.healthtrackapp.model.Medication;
import itc.healthtrackapp.model.PatientLink;
import itc.healthtrackapp.model.Role;
import itc.healthtrackapp.model.UserProfile;
import itc.healthtrackapp.service.AuthSession;
import itc.healthtrackapp.service.HealthMetricService;
import itc.healthtrackapp.service.MedicationService;
import itc.healthtrackapp.service.ReportService;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

public class PatientDetailController {
    @FXML private Label nameLabel;
    @FXML private Label conditionLabel;
    @FXML private Label roleHelpLabel;
    @FXML private Label codeLabel;
    @FXML private Label statusBadge;
    @FXML private Label bpLabel;
    @FXML private Label glucoseLabel;
    @FXML private Label pulseLabel;
    @FXML private Label bmiLabel;
    @FXML private Label recommendationLabel;
    @FXML private Label messageLabel;
    @FXML private VBox chartContainer;
    @FXML private VBox medicationsList;
    @FXML private VBox historyList;

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

    private final HealthMetricService metricService = new HealthMetricService();
    private final MedicationService medicationService = new MedicationService();
    private final ReportService reportService = new ReportService();
    private PatientLink link;
    private List<HealthMetric> currentMetrics = List.of();

    @FXML
    private void initialize() {
        link = PatientDetailContext.selected();
        if (link == null) {
            nameLabel.setText("Paciente no seleccionado");
            conditionLabel.setText("Regresa a la lista y elige un paciente.");
            codeLabel.setText("-");
            renderEmpty();
            return;
        }
        nameLabel.setText(value(link.getPacienteNombre(), "Paciente"));
        conditionLabel.setText(value(link.getPacienteCondicion(), "Sin condicion registrada"));
        codeLabel.setText(value(link.getCodigoPaciente(), "-"));
        configureForRole();
        loadMetrics();
        loadMedications();
    }

    @FXML
    private void onBack() {
        navigate("linked-patients-view.fxml");
    }

    @FXML
    private void onExportPdf() {
        if (link == null) {
            return;
        }
        Fx.runAsync(() -> reportService.exportPdf(profileFromLink(), currentMetrics),
                path -> showMessage("PDF generado: " + path),
                error -> showMessage("No se pudo generar PDF: " + error.getMessage()));
    }

    @FXML
    private void onExportExcel() {
        if (link == null) {
            return;
        }
        Fx.runAsync(() -> reportService.exportExcel(profileFromLink(), currentMetrics),
                path -> showMessage("Excel generado: " + path),
                error -> showMessage("No se pudo generar Excel: " + error.getMessage()));
    }

    private void loadMetrics() {
        Fx.runAsync(() -> metricService.listForPatient(AuthSession.current(), link.getPacienteUid()), metrics -> {
            currentMetrics = metrics;
            renderMetrics(metrics);
        }, error -> {
            renderEmpty();
            showMessage("No se pudieron cargar metricas: " + error.getMessage());
        });
    }

    private void renderMetrics(List<HealthMetric> metrics) {
        historyList.getChildren().clear();
        chartContainer.getChildren().clear();
        if (metrics.isEmpty()) {
            renderEmpty();
            return;
        }
        HealthMetric latest = metrics.get(0);
        statusBadge.setText(latest.getNivelAlerta() == null ? "Sin alerta" : latest.getNivelAlerta().label());
        if (latest.getNivelAlerta() == null) {
            statusBadge.getStyleClass().setAll("badge-info");
        } else {
            statusBadge.getStyleClass().setAll(switch (latest.getNivelAlerta()) {
                case NORMAL -> "badge-ok";
                case CUIDADO -> "badge-warn";
                case ATENCION -> "badge-err";
            });
        }
        bpLabel.setText((latest.getPresionSistolica() == null ? "-" : latest.getPresionSistolica())
                + "/" + (latest.getPresionDiastolica() == null ? "-" : latest.getPresionDiastolica()));
        glucoseLabel.setText(latest.getGlucosa() == null ? "-" : latest.getGlucosa().toString());
        pulseLabel.setText(latest.getFrecuenciaCardiaca() == null ? "-" : latest.getFrecuenciaCardiaca().toString());
        bmiLabel.setText(latest.getImc() == null ? "-" : latest.getImc().toString());
        recommendationLabel.setText(friendlyRecommendation(latest));
        renderCharts(metrics);
        metrics.stream().limit(10).forEach(metric -> historyList.getChildren().add(metricRow(metric)));
    }

    private void renderEmpty() {
        statusBadge.setText("Sin registros");
        statusBadge.getStyleClass().setAll("badge-info");
        bpLabel.setText("-");
        glucoseLabel.setText("-");
        pulseLabel.setText("-");
        bmiLabel.setText("-");
        recommendationLabel.setText("El paciente aun no tiene metricas registradas.");
        historyList.getChildren().clear();
        chartContainer.getChildren().clear();
        Label empty = new Label("Cuando el paciente registre metricas, apareceran aqui.");
        empty.getStyleClass().add("post-time");
        historyList.getChildren().add(empty);
        Label chartEmpty = new Label("Aun no hay datos suficientes para graficar.");
        chartEmpty.getStyleClass().add("post-time");
        chartContainer.getChildren().add(chartEmpty);
    }

    private void renderCharts(List<HealthMetric> metrics) {
        List<HealthMetric> ordered = metrics.stream()
                .filter(metric -> metric.getFecha() != null)
                .sorted(Comparator.comparing(HealthMetric::getFecha))
                .limit(30)
                .toList();
        if (ordered.isEmpty()) {
            return;
        }
        chartContainer.getChildren().setAll(buildPressureGlucoseChart(ordered), buildBodyPulseChart(ordered));
    }

    private LineChart<String, Number> buildPressureGlucoseChart(List<HealthMetric> metrics) {
        LineChart<String, Number> chart = new LineChart<>(new CategoryAxis(), new NumberAxis());
        chart.setTitle("Presion y glucosa");
        chart.setAnimated(false);
        chart.setCreateSymbols(true);
        chart.setMinHeight(220);

        XYChart.Series<String, Number> sys = new XYChart.Series<>();
        sys.setName("Sistolica");
        XYChart.Series<String, Number> dia = new XYChart.Series<>();
        dia.setName("Diastolica");
        XYChart.Series<String, Number> glucose = new XYChart.Series<>();
        glucose.setName("Glucosa");

        for (HealthMetric metric : metrics) {
            String day = DATE.format(metric.getFecha()).substring(0, 5);
            add(sys, day, metric.getPresionSistolica());
            add(dia, day, metric.getPresionDiastolica());
            add(glucose, day, metric.getGlucosa());
        }
        chart.getData().setAll(sys, dia, glucose);
        return chart;
    }

    private LineChart<String, Number> buildBodyPulseChart(List<HealthMetric> metrics) {
        LineChart<String, Number> chart = new LineChart<>(new CategoryAxis(), new NumberAxis());
        chart.setTitle("Peso, IMC y pulso");
        chart.setAnimated(false);
        chart.setCreateSymbols(true);
        chart.setMinHeight(220);

        XYChart.Series<String, Number> weight = new XYChart.Series<>();
        weight.setName("Peso");
        XYChart.Series<String, Number> bmi = new XYChart.Series<>();
        bmi.setName("IMC");
        XYChart.Series<String, Number> pulse = new XYChart.Series<>();
        pulse.setName("Pulso");

        for (HealthMetric metric : metrics) {
            String day = DATE.format(metric.getFecha()).substring(0, 5);
            add(weight, day, metric.getPeso());
            add(bmi, day, metric.getImc());
            add(pulse, day, metric.getFrecuenciaCardiaca());
        }
        chart.getData().setAll(weight, bmi, pulse);
        return chart;
    }

    private void add(XYChart.Series<String, Number> series, String day, Number value) {
        if (value != null) {
            series.getData().add(new XYChart.Data<>(day, value));
        }
    }

    private void loadMedications() {
        Fx.runAsync(() -> medicationService.listForPatient(AuthSession.current(), link.getPacienteUid()),
                this::renderMedications,
                error -> {
                    medicationsList.getChildren().clear();
                    Label label = new Label("No se pudieron cargar medicamentos: " + error.getMessage());
                    label.getStyleClass().add("post-time");
                    medicationsList.getChildren().add(label);
                });
    }

    private void renderMedications(List<Medication> medications) {
        medicationsList.getChildren().clear();
        if (medications.isEmpty()) {
            Label empty = new Label("El paciente no tiene medicamentos registrados.");
            empty.getStyleClass().add("post-time");
            medicationsList.getChildren().add(empty);
            return;
        }
        medications.forEach(medication -> medicationsList.getChildren().add(medicationRow(medication)));
    }

    private Node medicationRow(Medication medication) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("med-item-card");
        FontIcon icon = new FontIcon("fas-pills");
        icon.setIconSize(18);
        VBox text = new VBox(3);
        Label title = new Label(value(medication.getNombre(), "Medicamento") + " - " + value(medication.getDosis(), ""));
        title.getStyleClass().add("med-name");
        Label detail = new Label(value(medication.getFrecuencia(), "Sin frecuencia") + " | " + value(medication.getHora(), "Sin hora"));
        detail.getStyleClass().add("post-time");
        text.getChildren().addAll(title, detail);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label badge = new Label(medication.isActivo() ? "Activo" : "Inactivo");
        badge.getStyleClass().add(medication.isActivo() ? "badge-ok" : "badge-info");
        row.getChildren().addAll(icon, text, spacer, badge);
        return row;
    }

    private Node metricRow(HealthMetric metric) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("med-item-card");

        FontIcon icon = new FontIcon("fas-notes-medical");
        icon.setIconSize(18);

        VBox text = new VBox(3);
        Label title = new Label(metric.getFecha() == null ? "Registro sin fecha" : DATE.format(metric.getFecha()));
        title.getStyleClass().add("med-name");
        Label detail = new Label("PA " + val(metric.getPresionSistolica()) + "/" + val(metric.getPresionDiastolica())
                + " | Glucosa " + val(metric.getGlucosa())
                + " | Pulso " + val(metric.getFrecuenciaCardiaca())
                + " | IMC " + val(metric.getImc()));
        detail.getStyleClass().add("post-time");
        detail.setWrapText(true);
        text.getChildren().addAll(title, detail);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label badge = new Label(metric.getNivelAlerta() == null ? "sin alerta" : metric.getNivelAlerta().label());
        badge.getStyleClass().add(metric.getNivelAlerta() == null ? "badge-info" : switch (metric.getNivelAlerta()) {
            case NORMAL -> "badge-ok";
            case CUIDADO -> "badge-warn";
            case ATENCION -> "badge-err";
        });

        row.getChildren().addAll(icon, text, spacer, badge);
        return row;
    }

    private UserProfile profileFromLink() {
        UserProfile profile = new UserProfile();
        profile.setUid(link.getPacienteUid());
        profile.setRol(Role.PACIENTE);
        profile.setNombre(link.getPacienteNombre());
        profile.setCondicion(link.getPacienteCondicion());
        profile.setCodigoPaciente(link.getCodigoPaciente());
        return profile;
    }

    private void configureForRole() {
        Role role = AuthSession.current().profile().getRol();
        if (role == Role.FAMILIAR) {
            roleHelpLabel.setText("Vista familiar: revisa el estado general y pon atención especial a las alertas.");
        } else {
            roleHelpLabel.setText("Vista médica: historial, medicamentos, reportes y evolución del paciente.");
        }
    }

    private String friendlyRecommendation(HealthMetric latest) {
        String recommendation = value(latest.getRecomendacion(), "Sin recomendacion disponible.");
        if (AuthSession.current().profile().getRol() == Role.FAMILIAR) {
            return switch (latest.getNivelAlerta()) {
                case NORMAL -> "El estado registrado se ve estable. " + recommendation;
                case CUIDADO -> "Hay valores que conviene vigilar. Acompaña al paciente y revisen otra medicion. " + recommendation;
                case ATENCION -> "Hay una alerta importante. Si el paciente se siente mal, busquen apoyo medico. " + recommendation;
            };
        }
        return recommendation;
    }

    private void navigate(String fxml) {
        if (nameLabel.getScene() != null && nameLabel.getScene().lookup("#contentPane") instanceof StackPane pane) {
            AppNavigator.setContent(pane, fxml);
        }
    }

    private void showMessage(String text) {
        messageLabel.setText(text == null ? "" : text);
        messageLabel.setVisible(true);
        messageLabel.setManaged(true);
    }

    private static String val(Object value) {
        return value == null ? "-" : String.valueOf(value);
    }

    private static String value(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
