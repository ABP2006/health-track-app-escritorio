package itc.healthtrackapp.controller;

import itc.healthtrackapp.model.Medication;
import itc.healthtrackapp.service.AuthSession;
import itc.healthtrackapp.service.MedicationService;
import itc.healthtrackapp.service.OpenFdaService;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;

public class MedicationsController {
    @FXML private VBox todayMedsList;
    @FXML private VBox emptyTodayMsg;
    @FXML private VBox allMedsList;
    @FXML private Label totalMedsLabel;
    @FXML private VBox addMedForm;
    @FXML private TextField medNameField;
    @FXML private TextField medDoseField;
    @FXML private ComboBox<String> medFreqCombo;
    @FXML private TextField medTimeField;
    @FXML private Label medErrorLabel;

    private final MedicationService medicationService = new MedicationService();
    private final OpenFdaService openFdaService = new OpenFdaService();

    @FXML
    private void initialize() {
        medFreqCombo.getItems().setAll("Una vez al dia", "Dos veces al dia", "Cada 8 horas", "Cada 12 horas", "Cuando sea necesario");
        loadMedications();
    }

    @FXML private void onAddMedication() { addMedForm.setVisible(true); addMedForm.setManaged(true); }
    @FXML private void onHideForm() { addMedForm.setVisible(false); addMedForm.setManaged(false); }

    @FXML
    private void onSaveMedication() {
        if (medNameField.getText().trim().isBlank()) {
            showMessage("Escribe el nombre del medicamento.");
            return;
        }
        Medication medication = new Medication();
        medication.setNombre(medNameField.getText().trim());
        medication.setDosis(medDoseField.getText().trim());
        medication.setFrecuencia(medFreqCombo.getValue());
        medication.setHora(medTimeField.getText().trim());

        Fx.runAsync(() -> medicationService.save(AuthSession.current(), medication), saved -> {
            onHideForm();
            clearForm();
            loadMedications();
        }, error -> showMessage(error.getMessage()));
    }

    @FXML
    private void onSearchOpenFda() {
        Fx.runAsync(() -> openFdaService.searchDrugLabel(medNameField.getText().trim()),
                result -> showMessage(String.join("\n\n", result)),
                error -> showMessage("No se pudo consultar OpenFDA."));
    }

    private void loadMedications() {
        Fx.runAsync(() -> medicationService.list(AuthSession.current()), this::render, error -> showMessage(error.getMessage()));
    }

    private void render(List<Medication> medications) {
        todayMedsList.getChildren().clear();
        allMedsList.getChildren().clear();
        totalMedsLabel.setText(medications.size() + " medicamento" + (medications.size() == 1 ? "" : "s"));
        emptyTodayMsg.setVisible(medications.isEmpty());
        emptyTodayMsg.setManaged(medications.isEmpty());
        medications.forEach(medication -> {
            allMedsList.getChildren().add(row(medication, false));
            todayMedsList.getChildren().add(row(medication, true));
        });
    }

    private HBox row(Medication medication, boolean today) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("med-item-card");
        VBox info = new VBox(3);
        Label title = new Label(medication.getNombre() + " - " + safe(medication.getDosis()));
        title.getStyleClass().add("med-name");
        Label sub = new Label(safe(medication.getFrecuencia()) + "  " + safe(medication.getHora()));
        sub.getStyleClass().add("med-dose");
        info.getChildren().addAll(title, sub);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        if (today) {
            Button taken = new Button("Tomado");
            taken.getStyleClass().add("btn-small");
            taken.setOnAction(e -> todayMedsList.getChildren().remove(row));
            row.getChildren().addAll(info, spacer, taken);
        } else {
            Label badge = new Label("Activo");
            badge.getStyleClass().add("badge-ok");
            row.getChildren().addAll(info, spacer, badge);
        }
        return row;
    }

    private void clearForm() {
        medNameField.clear();
        medDoseField.clear();
        medFreqCombo.setValue(null);
        medTimeField.clear();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private void showMessage(String text) {
        medErrorLabel.setText(text);
        medErrorLabel.setVisible(true);
        medErrorLabel.setManaged(true);
    }
}
