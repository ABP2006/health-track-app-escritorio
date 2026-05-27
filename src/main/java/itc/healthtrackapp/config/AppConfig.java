package itc.healthtrackapp.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class AppConfig {
    private static final Properties PROPERTIES = loadProperties();

    private AppConfig() {
    }

    public static String firebaseApiKey() {
        return value("firebase.apiKey", "FIREBASE_API_KEY");
    }

    public static String firebaseProjectId() {
        String value = value("firebase.projectId", "FIREBASE_PROJECT_ID");
        return value.isBlank() ? "healthtrack-community" : value;
    }

    public static String openWeatherApiKey() {
        return value("openweather.apiKey", "OPENWEATHER_API_KEY");
    }

    public static String openFdaApiKey() {
        return value("openfda.apiKey", "OPENFDA_API_KEY");
    }

    public static boolean firebaseConfigured() {
        return !firebaseApiKey().isBlank() && !firebaseProjectId().isBlank();
    }

    private static String value(String propertyName, String envName) {
        String env = System.getenv(envName);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        return PROPERTIES.getProperty(propertyName, "").trim();
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        Path local = Path.of("config", "local.properties");
        if (Files.exists(local)) {
            try (InputStream in = Files.newInputStream(local)) {
                props.load(in);
            } catch (IOException ignored) {
            }
        }
        return props;
    }
}
