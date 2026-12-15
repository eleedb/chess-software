package software.ulpgc.chess.architecture.ports;

import java.util.Optional;

/** Which user is behind a session token (empty if there is no valid session). */
public interface SessionVerifier {
    Optional<String> userIdOf(String sessionToken);
}
