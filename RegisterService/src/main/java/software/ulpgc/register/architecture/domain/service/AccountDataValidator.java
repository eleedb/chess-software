package software.ulpgc.register.architecture.domain.service;

import software.ulpgc.register.architecture.domain.exception.InvalidAccountDataException;

import java.util.regex.Pattern;

/** Reglas de dominio sobre los datos de una cuenta. La política de contraseñas vive en AuthenticationService. */
public class AccountDataValidator {
    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9_]{3,20}$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    public void check(String username, String email) {
        if (username == null || !USERNAME.matcher(username).matches())
            throw new InvalidAccountDataException("El nombre de usuario debe tener 3-20 letras, números o '_'");
        if (email == null || email.length() > 254 || !EMAIL.matcher(email).matches())
            throw new InvalidAccountDataException("Email no válido");
    }
}
