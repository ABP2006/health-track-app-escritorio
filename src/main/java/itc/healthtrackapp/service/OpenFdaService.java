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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class OpenFdaService {
    private static final Gson GSON = new Gson();
    private final HttpClient http = HttpClient.newHttpClient();

    public List<String> searchDrugLabel(String query) throws IOException, InterruptedException {
        if (query == null || query.isBlank()) {
            return List.of("Escribe el nombre de un medicamento para consultar OpenFDA.");
        }

        String normalized = normalizeDrugName(query);
        List<String> result = requestDrugLabel(normalized);
        if (!normalized.equalsIgnoreCase(query.trim()) && result.stream().anyMatch(text -> text.startsWith("No encontre"))) {
            return requestDrugLabel(query.trim());
        }
        return result;
    }

    private List<String> requestDrugLabel(String query) throws IOException, InterruptedException {
        String apiKey = AppConfig.openFdaApiKey();
        String search = "openfda.brand_name:\"" + query.trim() + "\" OR openfda.generic_name:\"" + query.trim()
                + "\" OR openfda.substance_name:\"" + query.trim() + "\"";
        StringBuilder url = new StringBuilder("https://api.fda.gov/drug/label.json?");
        if (!apiKey.isBlank()) {
            url.append("api_key=").append(URLEncoder.encode(apiKey, StandardCharsets.UTF_8)).append("&");
        }
        url.append("search=").append(URLEncoder.encode(search, StandardCharsets.UTF_8));
        url.append("&limit=1");

        HttpRequest request = HttpRequest.newBuilder(URI.create(url.toString())).GET().build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 404) {
            return List.of("No encontre informacion para ese medicamento en OpenFDA.");
        }
        if (response.statusCode() >= 400) {
            return List.of("OpenFDA no respondio correctamente en este momento.");
        }

        JsonObject json = GSON.fromJson(response.body(), JsonObject.class);
        JsonArray results = json.has("results") ? json.getAsJsonArray("results") : new JsonArray();
        if (results.isEmpty()) {
            return List.of("No encontre informacion para ese medicamento en OpenFDA.");
        }

        JsonObject first = results.get(0).getAsJsonObject();
        List<String> output = new ArrayList<>();
        addFirst(output, first, "purpose", "Uso");
        addFirst(output, first, "indications_and_usage", "Indicaciones");
        addFirst(output, first, "warnings", "Advertencias");
        addFirst(output, first, "warnings_and_cautions", "Advertencias y cuidados");
        addFirst(output, first, "adverse_reactions", "Efectos reportados");
        addFirst(output, first, "drug_interactions", "Interacciones");
        if (output.isEmpty()) {
            output.add("OpenFDA encontro el medicamento, pero no devolvio campos resumibles.");
        }
        return output;
    }

    private static String normalizeDrugName(String query) {
        String key = query.trim().toLowerCase();
        Map<String, String> translations = new LinkedHashMap<>();
        translations.put("metformina", "metformin");
        translations.put("paracetamol", "acetaminophen");
        translations.put("insulina", "insulin");
        translations.put("atorvastatina", "atorvastatin");
        translations.put("lisinopril", "lisinopril");
        translations.put("losartan", "losartan");
        return translations.getOrDefault(key, query.trim());
    }

    private static void addFirst(List<String> output, JsonObject object, String key, String label) {
        if (!object.has(key) || !object.get(key).isJsonArray()) {
            return;
        }
        JsonArray values = object.getAsJsonArray(key);
        if (!values.isEmpty()) {
            String text = values.get(0).getAsString();
            if (text.length() > 360) {
                text = text.substring(0, 360) + "...";
            }
            output.add(label + ": " + text);
        }
    }
}
