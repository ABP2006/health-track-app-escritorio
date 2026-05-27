package itc.healthtrackapp.controller;

import itc.healthtrackapp.model.HealthMetric;
import itc.healthtrackapp.service.AuthSession;
import itc.healthtrackapp.service.HealthMetricService;
import itc.healthtrackapp.service.ReportService;
import javafx.fxml.FXML;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

public class ReportsController {
    @FXML private ComboBox<String> periodCombo;
    @FXML private Label daysRegistered;
    @FXML private Label avgSymptoms;
    @FXML private Label medCompliance;
    @FXML private Label avgWellness;
    @FXML private VBox chartContainer;
    @FXML private VBox topSymptomsList;
    @FXML private VBox medsAdherenceList;

    private static final DateTimeFormatter CHART_DATE =
            DateTimeFormatter.ofPattern("dd/MM").withZone(ZoneId.systemDefault());

    private final HealthMetricService metricService = new HealthMetricService();
    private final ReportService reportService = new ReportService();
    private List<HealthMetric> allMetrics = List.of();
    private List<HealthMetric> currentMetrics = List.of();

    @FXML
    private void initialize() {
        periodCombo.getItems().setAll("Ultimos 7 dias", "Ultimos 30 dias", "Ultimos 3 meses");
        periodCombo.setValue("Ultimos 30 dias");
        periodCombo.valueProperty().addListener((observable, oldValue, newValue) -> applyPeriod());
        loadData();
    }

    @FXML
    private void onExportPdf() {
        Fx.runAsync(() -> reportService.exportPdf(AuthSession.current().profile(), currentMetrics),
                path -> showInfo("PDF generado", path), error -> showInfo("No se pudo generar PDF: " + error.getMessage(), null));
    }

    @FXML
    private void onExportExcel() {
        Fx.runAsync(() -> reportService.exportExcel(AuthSession.current().profile(), currentMetrics),
                path -> showInfo("Excel generado", path), error -> showInfo("No se pudo generar Excel: " + error.getMessage(), null));
    }

    private void loadData() {
        Fx.runAsync(() -> metricService.list(AuthSession.current()), metrics -> {
            allMetrics = metrics;
            applyPeriod();
        }, error -> {
            allMetrics = List.of();
            currentMetrics = List.of();
            daysRegistered.setText("0");
            avgSymptoms.setText("-");
            medCompliance.setText("-");
            avgWellness.setText("-");
            chartContainer.getChildren().setAll(messageLabel("No se pudieron cargar las graficas."));
        });
    }

    private void applyPeriod() {
        Instant cutoff = cutoffForPeriod(periodCombo.getValue());
        List<HealthMetric> filtered = allMetrics.stream()
                .filter(metric -> metric.getFecha() != null)
                .filter(metric -> !metric.getFecha().isBefore(cutoff))
                .sorted(Comparator.comparing(HealthMetric::getFecha).reversed())
                .toList();

        currentMetrics = filtered;
        daysRegistered.setText(String.valueOf(filtered.size()));
        avgSymptoms.setText(avgGlucose(filtered));
        medCompliance.setText(String.valueOf(filtered.stream()
                .filter(m -> !"normal".equals(m.getNivelAlerta().value()))
                .count()));
        avgWellness.setText(avgBmi(filtered));
        renderCharts(filtered);
        renderSimpleLists(filtered);
    }

    private Instant cutoffForPeriod(String period) {
        Instant now = Instant.now();
        return switch (period == null ? "" : period) {
            case "Ultimos 7 dias" -> now.minusSeconds(7L * 24 * 60 * 60);
            case "Ultimos 3 meses" -> now.atZone(ZoneId.systemDefault()).minusMonths(3).toInstant();
            case "Ultimos 30 dias" -> now.minusSeconds(30L * 24 * 60 * 60);
            default -> Instant.EPOCH;
        };
    }

    private void renderCharts(List<HealthMetric> metrics) {
        chartContainer.getChildren().clear();
        if (metrics.isEmpty()) {
            chartContainer.getChildren().add(messageLabel("Aun no hay datos suficientes para graficar en este periodo."));
            return;
        }

        List<HealthMetric> ordered = metrics.stream()
                .filter(metric -> metric.getFecha() != null)
                .sorted(Comparator.comparing(HealthMetric::getFecha))
                .toList();

        chartContainer.getChildren().add(buildPressureGlucoseChart(ordered));
        chartContainer.getChildren().add(buildBodyPulseChart(ordered));
    }

    private LineChart<String, Number> buildPressureGlucoseChart(List<HealthMetric> metrics) {
        LineChart<String, Number> chart = new LineChart<>(new CategoryAxis(), new NumberAxis());
        chart.setTitle("Presion arterial y glucosa");
        chart.setCreateSymbols(true);
        chart.setLegendVisible(true);
        chart.setAnimated(false);
        chart.setMinHeight(220);

        XYChart.Series<String, Number> sys = new XYChart.Series<>();
        sys.setName("Sistolica");
        XYChart.Series<String, Number> dia = new XYChart.Series<>();
        dia.setName("Diastolica");
        XYChart.Series<String, Number> glucose = new XYChart.Series<>();
        glucose.setName("Glucosa");

        for (HealthMetric metric : metrics) {
            String day = CHART_DATE.format(metric.getFecha());
            add(sys, day, metric.getPresionSistolica());
            add(dia, day, metric.getPresionDiastolica());
            add(glucose, day, metric.getGlucosa());
        }
        chart.getData().setAll(List.of(sys, dia, glucose));
        return chart;
    }

    private LineChart<String, Number> buildBodyPulseChart(List<HealthMetric> metrics) {
        LineChart<String, Number> chart = new LineChart<>(new CategoryAxis(), new NumberAxis());
        chart.setTitle("Peso, IMC y pulso");
        chart.setCreateSymbols(true);
        chart.setLegendVisible(true);
        chart.setAnimated(false);
        chart.setMinHeight(220);

        XYChart.Series<String, Number> weight = new XYChart.Series<>();
        weight.setName("Peso");
        XYChart.Series<String, Number> bmi = new XYChart.Series<>();
        bmi.setName("IMC");
        XYChart.Series<String, Number> pulse = new XYChart.Series<>();
        pulse.setName("Pulso");

        for (HealthMetric metric : metrics) {
            String day = CHART_DATE.format(metric.getFecha());
            add(weight, day, metric.getPeso());
            add(bmi, day, metric.getImc());
            add(pulse, day, metric.getFrecuenciaCardiaca());
        }
        chart.getData().setAll(List.of(weight, bmi, pulse));
        return chart;
    }

    private void add(XYChart.Series<String, Number> series, String day, Number value) {
        if (value != null) {
            series.getData().add(new XYChart.Data<>(day, value));
        }
    }

    private void renderSimpleLists(List<HealthMetric> metrics) {
        topSymptomsList.getChildren().clear();
        medsAdherenceList.getChildren().clear();
        if (metrics.isEmpty()) {
            topSymptomsList.getChildren().add(messageLabel("Aun no hay registros para analizar en este periodo."));
            medsAdherenceList.getChildren().add(messageLabel("No hay alertas registradas en este periodo."));
            return;
        }
        HealthMetric latest = metrics.get(0);
        topSymptomsList.getChildren().add(messageLabel("Ultima recomendacion: " + latest.getRecomendacion()));
        topSymptomsList.getChildren().add(messageLabel("Promedio de presion: " + avgPressure(metrics)));
        topSymptomsList.getChildren().add(messageLabel("Tendencia de glucosa: " + trend(metrics.stream()
                .filter(m -> m.getGlucosa() != null)
                .map(m -> m.getGlucosa().doubleValue())
                .toList())));
        medsAdherenceList.getChildren().add(messageLabel("Estado actual: " + latest.getNivelAlerta().label()));
        medsAdherenceList.getChildren().add(messageLabel("Registros con alerta: " + metrics.stream()
                .filter(m -> !"normal".equals(m.getNivelAlerta().value()))
                .count()));
    }

    private String avgGlucose(List<HealthMetric> metrics) {
        double average = metrics.stream().filter(m -> m.getGlucosa() != null)
                .mapToInt(HealthMetric::getGlucosa).average().orElse(Double.NaN);
        return Double.isNaN(average) ? "-" : String.format("%.1f", average);
    }

    private String avgBmi(List<HealthMetric> metrics) {
        double average = metrics.stream().filter(m -> m.getImc() != null)
                .mapToDouble(HealthMetric::getImc).average().orElse(Double.NaN);
        return Double.isNaN(average) ? "-" : String.format("%.1f", average);
    }

    private String avgPressure(List<HealthMetric> metrics) {
        double sys = metrics.stream().filter(m -> m.getPresionSistolica() != null)
                .mapToInt(HealthMetric::getPresionSistolica).average().orElse(Double.NaN);
        double dia = metrics.stream().filter(m -> m.getPresionDiastolica() != null)
                .mapToInt(HealthMetric::getPresionDiastolica).average().orElse(Double.NaN);
        return Double.isNaN(sys) || Double.isNaN(dia) ? "-" : String.format("%.0f/%.0f", sys, dia);
    }

    private String trend(List<Double> values) {
        if (values.size() < 2) {
            return "sin datos suficientes";
        }
        double first = values.get(values.size() - 1);
        double latest = values.get(0);
        if (latest > first + 5) {
            return "subiendo";
        }
        if (latest < first - 5) {
            return "bajando";
        }
        return "estable";
    }

    private void showInfo(String text, Path path) {
        topSymptomsList.getChildren().add(0, messageLabel(path == null ? text : text + ": " + path));
    }

    private Label messageLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("post-content");
        label.setWrapText(true);
        return label;
    }
}
