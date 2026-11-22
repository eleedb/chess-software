package software.ulpgc.authentication.architecture.ports;

public interface PasswordHasher {
    String hash(String rawPassword);

    boolean matches(String rawPassword, String storedHash);
}
