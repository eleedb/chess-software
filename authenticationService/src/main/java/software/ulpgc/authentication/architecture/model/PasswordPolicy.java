package software.ulpgc.authentication.architecture.model;

public final class PasswordPolicy {
    public static final String REQUIREMENTS = "The password must have between 8 and 128 characters, with letters and numbers";

    private PasswordPolicy() {}

    public static boolean isValid(String password) {
        return password.length() >= 8 && password.length() <= 128
                && password.chars().anyMatch(Character::isLetter)
                && password.chars().anyMatch(Character::isDigit);
    }
}
