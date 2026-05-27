package itc.healthtrackapp.controller;

import itc.healthtrackapp.model.CommunityPost;
import itc.healthtrackapp.service.AuthSession;
import itc.healthtrackapp.service.CommunityService;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class CommunityController {
    @FXML private TextField searchField;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private TextArea newPostField;
    @FXML private ComboBox<String> postTagCombo;
    @FXML private VBox postsList;
    @FXML private Label postsCountLabel;

    private final CommunityService communityService = new CommunityService();
    private List<CommunityPost> posts = List.of();
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

    @FXML
    private void initialize() {
        List<String> categories = List.of("Todas", "Diabetes", "Hipertension", "Obesidad", "Alimentacion", "Actividad fisica", "General");
        categoryCombo.getItems().setAll(categories);
        categoryCombo.setValue("Todas");
        postTagCombo.getItems().setAll(categories.stream().filter(c -> !"Todas".equals(c)).toList());
        postTagCombo.setValue("General");
        searchField.textProperty().addListener((obs, old, text) -> render());
        categoryCombo.setOnAction(e -> render());
        loadPosts();
    }

    @FXML
    private void onPublishPost() {
        String content = newPostField.getText().trim();
        if (content.isBlank()) {
            return;
        }
        Fx.runAsync(() -> communityService.publish(AuthSession.current(), postTagCombo.getValue(), content), post -> {
            newPostField.clear();
            loadPosts();
        }, error -> newPostField.setText("No se pudo publicar: " + error.getMessage()));
    }

    private void loadPosts() {
        Fx.runAsync(() -> communityService.list(AuthSession.current()), result -> {
            posts = result;
            render();
        }, error -> {
            posts = List.of();
            render();
        });
    }

    private void render() {
        postsList.getChildren().clear();
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String category = categoryCombo.getValue();
        List<CommunityPost> filtered = posts.stream()
                .filter(post -> query.isBlank()
                        || post.getContent().toLowerCase().contains(query)
                        || post.getAuthorName().toLowerCase().contains(query))
                .filter(post -> category == null || "Todas".equals(category) || category.equals(post.getCategory()))
                .toList();
        postsCountLabel.setText(filtered.size() + " publicaciones");
        filtered.forEach(this::addPost);
    }

    private void addPost(CommunityPost post) {
        VBox card = new VBox(8);
        card.getStyleClass().add("post-card");
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        Label author = new Label(post.getAuthorName() + " - " + post.getAuthorRole().label());
        author.getStyleClass().add("post-author");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label tag = new Label("# " + post.getCategory());
        tag.getStyleClass().add("post-tag");
        header.getChildren().addAll(author, spacer, tag);
        Label content = new Label(post.getContent());
        content.setWrapText(true);
        content.getStyleClass().add("post-content");
        Label time = new Label(post.getCreatedAt() == null ? "" : DATE.format(post.getCreatedAt()));
        time.getStyleClass().add("post-time");
        card.getChildren().addAll(header, content, time);
        postsList.getChildren().add(card);
    }
}
