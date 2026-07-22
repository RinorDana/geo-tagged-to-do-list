package app.services;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URLEncoder;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class GeocodingService {

    private GeocodingService() {
    }

    public static class Coordinates {
        private final double lat;
        private final double lng;

        public Coordinates(double lat, double lng) {
            this.lat = lat;
            this.lng = lng;
        }

        public double getLat() {
            return lat;
        }

        public double getLng() {
            return lng;
        }
    }

    public static Coordinates geocodeAddress(String address) throws Exception {
        String encoded = URLEncoder.encode(address, StandardCharsets.UTF_8);
        String urlString =
                "https://nominatim.openstreetmap.org/search?q=" + encoded +
                "&format=jsonv2&limit=1";

        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");

        // Required: identify your app clearly
        conn.setRequestProperty("User-Agent", "GeoTagged/1.0 (student project)");

        conn.connect();

        int status = conn.getResponseCode();
        if (status != 200) {
            throw new RuntimeException("Geocoding request failed with HTTP " + status);
        }

        BufferedReader reader = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8)
        );

        StringBuilder response = new StringBuilder();
        String line;

        while ((line = reader.readLine()) != null) {
            response.append(line);
        }

        reader.close();
        conn.disconnect();

        String json = response.toString();

        if (json.equals("[]")) {
            return null;
        }

        Pattern latPattern = Pattern.compile("\"lat\"\\s*:\\s*\"([^\"]+)\"");
        Pattern lonPattern = Pattern.compile("\"lon\"\\s*:\\s*\"([^\"]+)\"");

        Matcher latMatcher = latPattern.matcher(json);
        Matcher lonMatcher = lonPattern.matcher(json);

        if (latMatcher.find() && lonMatcher.find()) {
            double lat = Double.parseDouble(latMatcher.group(1));
            double lng = Double.parseDouble(lonMatcher.group(1));
            return new Coordinates(lat, lng);
        }

        return null;
    }
}