package app.services;

public class Session {
    private static String name = "";
    private static String username = "";
    private static String email = "";
    private static String region = "";

    private Session() {
    }

    public static String getName() {
        return name;
    }

    public static void setName(String value) {
        name = value;
    }

    public static String getUsername() {
        return username;
    }

    public static void setUsername(String value) {
        username = value;
    }

    public static String getEmail() {
        return email;
    }

    public static void setEmail(String value) {
        email = value;
    }

    public static String getRegion() {
        return region;
    }

    public static void setRegion(String value) {
        region = value;
    }

    public static void clear() {
        name = "";
        username = "";
        email = "";
        region = "";
    }
}