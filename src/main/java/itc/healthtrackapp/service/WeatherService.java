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

public class WeatherService {
    private static final Gson GSON = new Gson();
    private final HttpClient http = HttpClient.newHttpClient();

    public WeatherInfo currentForCity(String city) throws IOException, InterruptedException {
        String key = AppConfig.openWeatherApiKey();
        if (key.isBlank()) {
            return new WeatherInfo("", "", "Clima no configurado");
        }
        String targetCity = city == null || city.isBlank() ? "Celaya,MX" : city.trim();
        String url = "https://api.openweathermap.org/data/2.5/weather?q="
                + URLEncoder.encode(targetCity, StandardCharsets.UTF_8)
                + "&appid=" + URLEncoder.encode(key, StandardCharsets.UTF_8)
                + "&units=metric&lang=es";
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).GET().build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 400) {
            return new WeatherInfo(targetCity, "", "Clima no disponible para " + targetCity);
        }
        JsonObject json = GSON.fromJson(response.body(), JsonObject.class);
        JsonArray weather = json.has("weather") ? json.getAsJsonArray("weather") : new JsonArray();
        String main = weather.isEmpty() ? "" : weather.get(0).getAsJsonObject().get("main").getAsString();
        String description = weather.isEmpty() ? "" : weather.get(0).getAsJsonObject().get("description").getAsString();
        double temp = json.has("main") ? json.getAsJsonObject("main").get("temp").getAsDouble() : Double.NaN;
        String summary = Double.isNaN(temp) ? description : description + ", " + Math.round(temp) + " C";
        return new WeatherInfo(targetCity, main, summary);
    }

    public String activityAdvice(WeatherInfo info) {
        String main = info.main() == null ? "" : info.main().toLowerCase();
        String summary = info.summary() == null ? "" : info.summary().toLowerCase();
        if (summary.contains("no configurado") || summary.contains("no disponible")) {
            return "Puedes hacer movimiento suave en casa si te sientes estable.";
        }
        if (main.contains("rain") || main.contains("thunderstorm") || main.contains("drizzle")) {
            return "Clima lluvioso: mejor ejercicio suave en casa.";
        }
        if (main.contains("clear") || main.contains("clouds")) {
            return "Clima adecuado: caminata ligera si tus valores estan estables.";
        }
        return "Actividad sugerida: movimiento suave y seguro segun como te sientas.";
    }

    public record WeatherInfo(String city, String main, String summary) {
    }
}
