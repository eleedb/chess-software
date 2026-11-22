package software.ulpgc.register.architecture.ports;

import java.util.Optional;

/** Averigua qué usuario hay detrás de un token de sesión. */
public interface SessionVerifier {
    Optional<String> userIdOf(String sessionToken);
}
