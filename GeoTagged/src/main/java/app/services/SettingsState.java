package app.services;

public class SettingsState {
    private static String language = "English";
    private static String distanceUnit = "Miles";
    private static String theme = "Dark";

    private SettingsState() {
    }

    public static String getLanguage() {
        return language;
    }

    public static void setLanguage(String newLanguage) {
        if (newLanguage != null && !newLanguage.isBlank()) {
            language = newLanguage;
        }
    }

    public static String getDistanceUnit() {
        return distanceUnit;
    }

    public static void setDistanceUnit(String newDistanceUnit) {
        if (newDistanceUnit != null && !newDistanceUnit.isBlank()) {
            distanceUnit = newDistanceUnit;
        }
    }

    public static String getTheme() {
        return theme;
    }

    public static void setTheme(String newTheme) {
        if (newTheme != null && !newTheme.isBlank()) {
            theme = newTheme;
        }
    }

    public static boolean isLightTheme() {
        return "Light".equals(theme);
    }
}
