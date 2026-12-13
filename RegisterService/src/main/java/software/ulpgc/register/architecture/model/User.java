package software.ulpgc.register.architecture.model;

import java.time.Instant;
import java.util.regex.Pattern;

public record User(String id, String username, String email, Instant registeredAt) {
    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_]{3,20}");
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    public static boolean isValidUsername(String username) {
        return USERNAME.matcher(username).matches();
    }

    public static boolean isValidEmail(String email) {
        return EMAIL.matcher(email).matches();
    }

    public boolean conflictsWith(User other) {
        return id.equals(other.id)
                || username.equalsIgnoreCase(other.username)
                || email.equalsIgnoreCase(other.email);
    }
}
