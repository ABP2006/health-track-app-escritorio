package itc.healthtrackapp.service;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class WgerService {
    private static final Gson GSON = new Gson();
    private final HttpClient http = HttpClient.newHttpClient();

    public List<String> searchExercises(String query) throws IOException, InterruptedException {
        String term = query == null || query.isBlank() ? "walk" : query.trim();
        String url = "https://wger.de/api/v2/exercise/search/?term="
                + URLEncoder.encode(term, StandardCharsets.UTF_8);
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).GET().build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 400) {
            return fallback(term);
        }
        JsonObject json = GSON.fromJson(response.body(), JsonObject.class);
        JsonArray suggestions = json.has("suggestions") ? json.getAsJsonArray("suggestions") : new JsonArray();
        List<String> results = new ArrayList<>();
        suggestions.forEach(item -> {
            JsonObject obj = item.getAsJsonObject();
            if (obj.has("value")) {
                results.add(obj.get("value").getAsString());
            }
        });
        return results.isEmpty() ? fallback(term) : results.stream().limit(5).toList();
    }

    private static List<String> fallback(String term) {
        String normalized = term == null ? "" : term.toLowerCase();
        if (normalized.contains("walk") || normalized.contains("camin")) {
            return List.of("Caminata ligera", "Estiramientos en silla", "Movilidad suave de brazos");
        }
        return List.of("Actividad suave de bajo impacto", "Estiramientos lentos", "Respiracion y movilidad ligera");
    }
}
