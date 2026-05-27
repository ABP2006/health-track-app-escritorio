package itc.healthtrackapp;

import javafx.scene.Scene;

public class ThemeManager {

    public enum Theme {
        DARK, LIGHT
    }

    private static final String DARK_CSS  = "/itc/healthtrackapp/css/dark.css";
    private static final String LIGHT_CSS = "/itc/healthtrackapp/css/light.css";

    private static Theme currentTheme = Theme.LIGHT;

    public static void apply(Scene scene) {
        apply(scene, currentTheme);
    }

    public static void setTheme(Scene scene, Theme theme) {
        currentTheme = theme;
        apply(scene, theme);
    }

    public static Theme getCurrent() {
        return currentTheme;
    }

    private static void apply(Scene scene, Theme theme) {
        scene.getStylesheets()
             .removeIf(s -> s.contains("/css/dark.css") || s.contains("/css/light.css"));

        String cssPath = (theme == Theme.DARK) ? DARK_CSS : LIGHT_CSS;
        String cssUrl  = ThemeManager.class.getResource(cssPath).toExternalForm();
        scene.getStylesheets().add(cssUrl);
    }
}
