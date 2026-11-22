package software.ulpgc.match.architecture.ports;

import java.util.Optional;

/** Puerto hacia AuthenticationService: qué usuario hay detrás de un token de sesión. */
public interface SessionVerifier {
    Optional<String> userIdOf(String sessionToken);
}
