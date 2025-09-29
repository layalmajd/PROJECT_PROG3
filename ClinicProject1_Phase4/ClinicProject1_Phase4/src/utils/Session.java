package utils;

public final class Session {
    private static String firstName;

    private Session() {}

    public static void setFirstName(String name) {
        firstName = (name == null ? "" : name.trim());
    }

    public static String getFirstName() {
        return firstName;
    }

    public static void clear() {
        firstName = null;
    }
}
