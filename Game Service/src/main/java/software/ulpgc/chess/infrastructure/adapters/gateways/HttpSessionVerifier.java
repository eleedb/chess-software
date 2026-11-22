package software.ulpgc.chess.infrastructure.adapters.gateways;

import software.ulpgc.chess.architecture.domain.exception.ServiceUnavailableException;
import software.ulpgc.chess.architecture.ports.SessionVerifier;
import software.ulpgc.chess.infrastructure.adapters.http.HttpJsonClient;

import java.util.Optional;

/** Pregunta a AuthenticationService (GET /api/auth/session) a quién pertenece un token. */
public class HttpSessionVerifier implements SessionVerifier {
    private final HttpJsonClient auth;

    public HttpSessionVerifier(HttpJsonClient auth) {
        this.auth = auth;
    }

    @Override
    public Optional<String> userIdOf(String sessionToken) {
        HttpJsonClient.Reply reply = auth.get("/api/auth/session", sessionToken);
        if (reply.ok()) return Optional.ofNullable(reply.field("userId"));
        if (reply.status() == 401) return Optional.empty();
        throw new ServiceUnavailableException("authentication (HTTP " + reply.status() + ")");
    }
}
