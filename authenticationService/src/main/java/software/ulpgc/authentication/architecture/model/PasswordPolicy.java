package software.ulpgc.authentication.architecture.model;

public final class PasswordPolicy {
    public static final String REQUIREMENTS = "La contraseña debe tener entre 8 y 128 caracteres, con letras y números";

    private PasswordPolicy() {}

    public static boolean isValid(String password) {
        return password.length() >= 8 && password.length() <= 128
                && password.chars().anyMatch(Character::isLetter)
                && password.chars().anyMatch(Character::isDigit);
    }
}
