package software.ulpgc.authentication.architecture.operations;

import software.ulpgc.authentication.architecture.Operation;
import software.ulpgc.authentication.architecture.Response;
import software.ulpgc.authentication.architecture.model.Session;
import software.ulpgc.authentication.architecture.ports.SessionRepository;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/**
 * Dice a quién pertenece un token de sesión. La usan los demás servicios
 * (y puede usarla nginx con auth_request) para saber quién hace la petición.
 */
public class VerifySessionOperation implements Operation {
    private final SessionRepository sessions;
    private final Clock clock;

    public VerifySessionOperation(SessionRepository sessions, Clock clock) {
        this.sessions = sessions;
        this.clock = clock;
    }

    @Override
    public Output execute(Input input) {
        String token = input.get(Input.SESSION_TOKEN);
        if (token == null) return Response.error(401, "Falta el token de sesión");

        Optional<Session> session = sessions.find(token);
        Instant now = clock.instant();
        if (session.isEmpty() || session.get().isExpiredAt(now)) {
            session.ifPresent(s -> sessions.remove(s.token()));
            return Response.error(401, "Sesión no válida o caducada");
        }
        return Response.ok(Map.of(
                "userId", session.get().userId(),
                "expiresAt", session.get().expiresAt().toString()));
    }
}
