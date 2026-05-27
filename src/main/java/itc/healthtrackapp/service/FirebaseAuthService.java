package itc.healthtrackapp.service;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import itc.healthtrackapp.config.AppConfig;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class FirebaseAuthService {
    private static final Gson GSON = new Gson();
    private final HttpClient http = HttpClient.newHttpClient();

    public AuthSession signIn(String email, String password) throws IOException, InterruptedException {
        return authenticate("signInWithPassword", email, password, null);
    }

    public AuthSession signUp(String email, String password, String displayName) throws IOException, InterruptedException {
        return authenticate("signUp", email, password, displayName);
    }

    private AuthSession authenticate(String action, String email, String password, String displayName)
            throws IOException, InterruptedException {
        if (!AppConfig.firebaseConfigured()) {
            throw new IllegalStateException("Falta configurar firebase.apiKey en config/local.properties.");
        }

        JsonObject body = new JsonObject();
        body.addProperty("email", email);
        body.addProperty("password", password);
        body.addProperty("returnSecureToken", true);
        if (displayName != null && !displayName.isBlank()) {
            body.addProperty("displayName", displayName);
        }

        String url = "https://identitytoolkit.googleapis.com/v1/accounts:" + action
                + "?key=" + AppConfig.firebaseApiKey();

        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body)))
                .build();

        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        JsonObject json = GSON.fromJson(response.body(), JsonObject.class);

        if (response.statusCode() >= 400) {
            throw new IllegalStateException(toFriendlyAuthError(json));
        }

        String uid = string(json, "localId");
        String idToken = string(json, "idToken");
        String refreshToken = string(json, "refreshToken");
        return new AuthSession(uid, email, idToken, refreshToken);
    }

    private static String toFriendlyAuthError(JsonObject json) {
        String message = "";
        if (json != null && json.has("error")) {
            JsonObject error = json.getAsJsonObject("error");
            if (error.has("message")) {
                message = error.get("message").getAsString();
            }
        }
        return switch (message) {
            case "EMAIL_EXISTS" -> "Ese correo ya esta registrado.";
            case "EMAIL_NOT_FOUND", "INVALID_LOGIN_CREDENTIALS", "INVALID_PASSWORD" ->
                    "Correo o contrasena incorrectos.";
            case "WEAK_PASSWORD : Password should be at least 6 characters" ->
                    "La contrasena debe tener al menos 6 caracteres.";
            default -> message.isBlank() ? "No se pudo conectar con Firebase Auth." : message;
        };
    }

    private static String string(JsonObject json, String key) {
        return json != null && json.has(key) && !json.get(key).isJsonNull()
                ? json.get(key).getAsString()
                : "";
    }
}
