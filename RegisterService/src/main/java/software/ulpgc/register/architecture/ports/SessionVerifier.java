package software.ulpgc.register.architecture.ports;

import java.util.Optional;

/** Qué usuario hay detrás de un token de sesión (vacío si no hay sesión válida). */
public interface SessionVerifier {
    Optional<String> userIdOf(String sessionToken);
}
