package itc.healthtrackapp.controller;

import itc.healthtrackapp.model.Role;
import itc.healthtrackapp.model.UserProfile;
import itc.healthtrackapp.service.AuthSession;
import itc.healthtrackapp.service.UserService;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.Comparator;
import java.util.List;

public class AdminUsersController {
    @FXML private Label messageLabel;
    @FXML private VBox usersList;

    private final UserService userService = new UserService();

    @FXML
    private void initialize() {
        loadUsers();
    }

    @FXML
    private void onRefresh() {
        loadUsers();
    }

    private void loadUsers() {
        Fx.runAsync(() -> userService.listUsers(AuthSession.current()), this::renderUsers,
                error -> messageLabel.setText("No se pudieron cargar usuarios: " + error.getMessage()));
    }

    private void renderUsers(List<UserProfile> users) {
        usersList.getChildren().clear();
        messageLabel.setText(users.size() + " usuarios encontrados.");
        users.stream()
                .sorted(Comparator.comparing(UserProfile::getNombre, Comparator.nullsLast(String::compareToIgnoreCase)))
                .forEach(user -> usersList.getChildren().add(row(user)));
    }

    private HBox row(UserProfile user) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("med-item-card");

        VBox info = new VBox(3);
        Label name = new Label(user.getNombre());
        name.getStyleClass().add("med-name");
        Label email = new Label(user.getCorreo() + " | " + user.getUid());
        email.getStyleClass().add("post-time");
        info.getChildren().addAll(name, email);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        ComboBox<Role> roleBox = new ComboBox<>();
        roleBox.getItems().setAll(Role.values());
        roleBox.setValue(user.getRol());
        roleBox.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(Role role) { return role == null ? "" : role.label(); }
            @Override public Role fromString(String string) { return Role.fromValue(string); }
        });

        CheckBox active = new CheckBox("Activo");
        active.setSelected(user.isActivo());

        Button save = new Button("Guardar");
        save.getStyleClass().add("btn-secondary");
        save.setOnAction(e -> {
            user.setRol(roleBox.getValue());
            user.setActivo(active.isSelected());
            Fx.runAsync(() -> {
                userService.adminUpdateUser(AuthSession.current(), user);
                return user;
            }, updated -> messageLabel.setText("Usuario actualizado: " + updated.getCorreo()),
                    error -> messageLabel.setText("No se pudo guardar. Revisa reglas de Firestore para admin."));
        });

        row.getChildren().addAll(info, spacer, roleBox, active, save);
        return row;
    }
}
