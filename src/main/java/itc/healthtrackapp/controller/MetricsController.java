package itc.healthtrackapp.controller;

import itc.healthtrackapp.model.HealthMetric;
import itc.healthtrackapp.service.AuthSession;
import itc.healthtrackapp.service.HealthMetricService;
import itc.healthtrackapp.service.RecommendationService;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class MetricsController {
    @FXML private Label focusLabel;
    @FXML private Label todayDateLabel;
    @FXML private TextField systolicField;
    @FXML private TextField diastolicField;
    @FXML private TextField glucoseField;
    @FXML private TextField weightField;
    @FXML private TextField heartRateField;
    @FXML private Label bmiPreviewLabel;
    @FXML private TextArea notesField;
    @FXML private Label messageLabel;
    @FXML private Button saveButton;
    @FXML private VBox historyList;
    @FXML private Label historyCountLabel;

    private final HealthMetricService metricService = new HealthMetricService();
    private final RecommendationService recommendationService = new RecommendationService();
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

    @FXML
    private void initialize() {
        todayDateLabel.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        focusLabel.setText(recommendationService.conditionFocus(AuthSession.current().profile()));
        loadHistory();
    }

    @FXML
    private void onSave() {
        messageLabel.setVisible(false);
        HealthMetric metric = readMetric();
        if (isEmpty(metric)) {
            showMessage("Agrega al menos una métrica para guardar.");
            return;
        }
        saveButton.setDisable(true);
        Fx.runAsync(() -> metricService.save(AuthSession.current(), metric), saved -> {
            saveButton.setDisable(false);
            onClear();
            showMessage("Registro guardado. " + saved.getRecomendacion());
            loadHistory();
        }, error -> {
            saveButton.setDisable(false);
            showMessage(error.getMessage());
        });
    }

    @FXML
    private void onClear() {
        systolicField.clear();
        diastolicField.clear();
        glucoseField.clear();
        weightField.clear();
        heartRateField.clear();
        notesField.clear();
        bmiPreviewLabel.setText("Se calculará automáticamente");
    }

    private void loadHistory() {
        Fx.runAsync(() -> metricService.list(AuthSession.current()), this::renderHistory,
                error -> showMessage("No se pudo cargar historial: " + error.getMessage()));
    }

    private void renderHistory(List<HealthMetric> metrics) {
        historyList.getChildren().clear();
        historyCountLabel.setText(metrics.size() + " registros");
        metrics.stream().limit(10).forEach(metric -> {
            HBox row = new HBox(12);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("med-item-card");
            VBox info = new VBox(3);
            Label date = new Label(metric.getFecha() == null ? "Sin fecha" : DATE_TIME.format(metric.getFecha()));
            date.getStyleClass().add("post-author");
            Label values = new Label("PA " + val(metric.getPresionSistolica()) + "/" + val(metric.getPresionDiastolica())
                    + "   Glucosa " + val(metric.getGlucosa())
                    + "   Peso " + val(metric.getPeso())
                    + "   IMC " + val(metric.getImc())
                    + "   Pulso " + val(metric.getFrecuenciaCardiaca()));
            values.getStyleClass().add("post-time");
            info.getChildren().addAll(date, values);
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Label badge = new Label(metric.getNivelAlerta().label());
            badge.getStyleClass().add(switch (metric.getNivelAlerta()) {
                case NORMAL -> "badge-ok";
                case CUIDADO -> "badge-warn";
                case ATENCION -> "badge-err";
            });
            row.getChildren().addAll(info, spacer, badge);
            historyList.getChildren().add(row);
        });
    }

    private HealthMetric readMetric() {
        HealthMetric metric = new HealthMetric();
        metric.setPresionSistolica(parseInt(systolicField.getText()));
        metric.setPresionDiastolica(parseInt(diastolicField.getText()));
        metric.setGlucosa(parseInt(glucoseField.getText()));
        metric.setPeso(parseDouble(weightField.getText()));
        metric.setFrecuenciaCardiaca(parseInt(heartRateField.getText()));
        metric.setNota(notesField.getText());
        return metric;
    }

    private boolean isEmpty(HealthMetric metric) {
        return metric.getPresionSistolica() == null
                && metric.getPresionDiastolica() == null
                && metric.getGlucosa() == null
                && metric.getPeso() == null
                && metric.getFrecuenciaCardiaca() == null;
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

    private String val(Object value) {
        return value == null ? "-" : String.valueOf(value);
    }

    private void showMessage(String text) {
        messageLabel.setText(text);
        messageLabel.setVisible(true);
        messageLabel.setManaged(true);
    }
}
