package itc.healthtrackapp.controller;

import itc.healthtrackapp.model.PatientLink;
import itc.healthtrackapp.model.Role;
import itc.healthtrackapp.service.AuthSession;
import itc.healthtrackapp.service.PatientLinkService;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class LinkedPatientsController {
    @FXML private Label titleLabel;
    @FXML private Label subtitleLabel;
    @FXML private TextField patientCodeField;
    @FXML private Button linkButton;
    @FXML private Label messageLabel;
    @FXML private Label countLabel;
    @FXML private VBox patientsList;

    private final PatientLinkService patientLinkService = new PatientLinkService();
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.systemDefault());

    @FXML
    private void initialize() {
        Role role = AuthSession.current().profile().getRol();
        if (role == Role.FAMILIAR) {
            titleLabel.setText("Seguimiento familiar");
            subtitleLabel.setText("Consulta el estado de tus pacientes vinculados de forma simple.");
        }
        loadPatients();
    }

    @FXML
    private void onLinkPatient() {
        hideMessage();
        linkButton.setDisable(true);
        Fx.runAsync(() -> patientLinkService.linkByPatientCode(AuthSession.current(), patientCodeField.getText()), link -> {
            patientCodeField.clear();
            linkButton.setDisable(false);
            showMessage("Paciente vinculado correctamente.");
            loadPatients();
        }, error -> {
            linkButton.setDisable(false);
            showMessage(error.getMessage());
        });
    }

    private void loadPatients() {
        Fx.runAsync(() -> patientLinkService.listLinkedPatients(AuthSession.current()), this::renderPatients,
                error -> showMessage("No se pudieron cargar pacientes: " + error.getMessage()));
    }

    private void renderPatients(List<PatientLink> links) {
        patientsList.getChildren().clear();
        countLabel.setText(links.size() + " paciente" + (links.size() == 1 ? "" : "s"));
        if (links.isEmpty()) {
            Label empty = new Label("Aun no tienes pacientes vinculados.");
            empty.getStyleClass().add("post-time");
            patientsList.getChildren().add(empty);
            return;
        }
        links.forEach(link -> {
            HBox row = new HBox(12);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("med-item-card");
            VBox info = new VBox(4);
            Label name = new Label(link.getPacienteNombre());
            name.getStyleClass().add("med-name");
            Label details = new Label(value(link.getPacienteCondicion(), "Sin condicion") + " | Codigo " + value(link.getCodigoPaciente(), "-")
                    + " | Desde " + (link.getFechaInicio() == null ? "-" : DATE.format(link.getFechaInicio())));
            details.getStyleClass().add("post-time");
            info.getChildren().addAll(name, details);
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Label badge = new Label(link.getEstado() == null || link.getEstado().isBlank() ? "activo" : link.getEstado());
            badge.getStyleClass().add("badge-ok");
            Button viewButton = new Button("Ver");
            viewButton.getStyleClass().add("btn-small");
            viewButton.setOnAction(event -> openPatient(link));
            row.getChildren().addAll(info, spacer, badge, viewButton);
            patientsList.getChildren().add(row);
        });
    }

    private void openPatient(PatientLink link) {
        PatientDetailContext.select(link);
        if (patientsList.getScene() == null) {
            return;
        }
        if (patientsList.getScene().lookup("#contentPane") instanceof StackPane pane) {
            AppNavigator.setContent(pane, "patient-detail-view.fxml");
        }
    }

    private void showMessage(String text) {
        messageLabel.setText(text == null ? "" : text);
        messageLabel.setVisible(true);
        messageLabel.setManaged(true);
    }

    private void hideMessage() {
        messageLabel.setVisible(false);
        messageLabel.setManaged(false);
    }

    private static String value(String text, String fallback) {
        return text == null || text.isBlank() ? fallback : text;
    }
}
