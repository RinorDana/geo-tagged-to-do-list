package app.services;

public class LocationState {
    private static Double selectedLat = null;
    private static Double selectedLng = null;
    private static Double currentLat = null;
    private static Double currentLng = null;

    public static void setSelected(double lat, double lng) {
        selectedLat = lat;
        selectedLng = lng;
    }

    public static Double getSelectedLat() {
        return selectedLat;
    }

    public static Double getSelectedLng() {
        return selectedLng;
    }

    public static void setCurrent(double lat, double lng) {
        currentLat = lat;
        currentLng = lng;
    }

    public static Double getCurrentLat() {
        return currentLat;
    }

    public static Double getCurrentLng() {
        return currentLng;
    }

    public static void clear() {
        selectedLat = null;
        selectedLng = null;
    }
}
