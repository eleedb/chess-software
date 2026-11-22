package software.ulpgc.match.architecture.operations;

import software.ulpgc.match.architecture.Operation;
import software.ulpgc.match.architecture.ports.SessionVerifier;

import java.util.Optional;

/** Obtiene el usuario que hace la petición a partir del token de sesión (cabecera Authorization: Bearer). */
final class SessionUser {
    private SessionUser() {}

    /** @throws software.ulpgc.match.architecture.domain.exception.ServiceUnavailableException si Auth no responde */
    static Optional<String> of(Operation.Input input, SessionVerifier sessions) {
        String token = input.get(Operation.Input.SESSION_TOKEN);
        return token == null ? Optional.empty() : sessions.userIdOf(token);
    }
}
