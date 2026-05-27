package itc.healthtrackapp.service;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import itc.healthtrackapp.config.AppConfig;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class FirestoreService {
    private static final Gson GSON = new Gson();
    private final HttpClient http = HttpClient.newHttpClient();

    public Optional<Map<String, Object>> getDocument(String documentPath, String idToken)
            throws IOException, InterruptedException {
        HttpResponse<String> response = send("GET", documentPath, idToken, null);
        if (response.statusCode() == 404) {
            return Optional.empty();
        }
        ensureOk(response);
        return Optional.of(FirestoreMapper.fields(GSON.fromJson(response.body(), JsonObject.class)));
    }

    public void setDocument(String documentPath, Map<String, Object> values, String idToken)
            throws IOException, InterruptedException {
        HttpResponse<String> response = send("PATCH", documentPath, idToken, FirestoreMapper.document(values));
        ensureOk(response);
    }

    public void updateDocument(String documentPath, Map<String, Object> values, String idToken)
            throws IOException, InterruptedException {
        setDocument(documentPath, values, idToken);
    }

    public String addDocument(String collectionPath, Map<String, Object> values, String idToken)
            throws IOException, InterruptedException {
        HttpResponse<String> response = send("POST", collectionPath, idToken, FirestoreMapper.document(values));
        ensureOk(response);
        JsonObject json = GSON.fromJson(response.body(), JsonObject.class);
        return FirestoreMapper.documentId(json);
    }

    public List<FirestoreDocument> listDocuments(String collectionPath, String idToken)
            throws IOException, InterruptedException {
        List<FirestoreDocument> result = new ArrayList<>();
        String pageToken = "";
        do {
            HttpResponse<String> response = sendList(collectionPath, idToken, pageToken);
            if (response.statusCode() == 404) {
                return result;
            }
            ensureOk(response);
            JsonObject json = GSON.fromJson(response.body(), JsonObject.class);
            JsonArray docs = json.has("documents") ? json.getAsJsonArray("documents") : new JsonArray();
            docs.forEach(item -> {
                JsonObject document = item.getAsJsonObject();
                result.add(new FirestoreDocument(
                        FirestoreMapper.documentId(document),
                        FirestoreMapper.fields(document)));
            });
            pageToken = json.has("nextPageToken") ? json.get("nextPageToken").getAsString() : "";
        } while (!pageToken.isBlank());
        return result;
    }

    private HttpResponse<String> sendList(String path, String idToken, String pageToken)
            throws IOException, InterruptedException {
        StringBuilder url = new StringBuilder(baseUrl())
                .append("/")
                .append(encodePath(path))
                .append("?pageSize=300");
        if (pageToken != null && !pageToken.isBlank()) {
            url.append("&pageToken=")
                    .append(URLEncoder.encode(pageToken, StandardCharsets.UTF_8));
        }
        HttpRequest request = HttpRequest.newBuilder(URI.create(url.toString()))
                .header("Authorization", "Bearer " + idToken)
                .header("Content-Type", "application/json")
                .GET()
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> send(String method, String path, String idToken, JsonObject body)
            throws IOException, InterruptedException {
        String url = baseUrl() + "/" + encodePath(path);
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .header("Authorization", "Bearer " + idToken)
                .header("Content-Type", "application/json");

        if ("GET".equals(method)) {
            builder.GET();
        } else if ("POST".equals(method)) {
            builder.POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body)));
        } else {
            builder.method(method, HttpRequest.BodyPublishers.ofString(GSON.toJson(body)));
        }
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String baseUrl() {
        return "https://firestore.googleapis.com/v1/projects/" + AppConfig.firebaseProjectId()
                + "/databases/(default)/documents";
    }

    private static String encodePath(String path) {
        String[] parts = path.split("/");
        List<String> encoded = new ArrayList<>();
        for (String part : parts) {
            encoded.add(URLEncoder.encode(part, StandardCharsets.UTF_8).replace("+", "%20"));
        }
        return String.join("/", encoded);
    }

    private static void ensureOk(HttpResponse<String> response) {
        if (response.statusCode() >= 400) {
            throw new IllegalStateException("Firestore respondio " + response.statusCode() + ": " + response.body());
        }
    }

    public record FirestoreDocument(String id, Map<String, Object> fields) {
    }
}
