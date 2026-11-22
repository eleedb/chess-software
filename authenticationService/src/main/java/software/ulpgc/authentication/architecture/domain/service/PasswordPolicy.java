package software.ulpgc.authentication.architecture.domain.service;

import software.ulpgc.authentication.architecture.domain.exception.WeakPasswordException;

/** Regla de dominio: qué se considera una contraseña aceptable. */
public class PasswordPolicy {
    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 128;

    public void check(String password) {
        if (password == null || password.length() < MIN_LENGTH)
            throw new WeakPasswordException("La contraseña debe tener al menos " + MIN_LENGTH + " caracteres");
        if (password.length() > MAX_LENGTH)
            throw new WeakPasswordException("La contraseña no puede superar " + MAX_LENGTH + " caracteres");
        if (password.chars().noneMatch(Character::isLetter) || password.chars().noneMatch(Character::isDigit))
            throw new WeakPasswordException("La contraseña debe contener letras y números");
    }
}
