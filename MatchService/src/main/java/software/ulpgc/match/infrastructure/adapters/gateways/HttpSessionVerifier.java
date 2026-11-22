package software.ulpgc.match.infrastructure.adapters.gateways;

import software.ulpgc.match.architecture.domain.exception.ServiceUnavailableException;
import software.ulpgc.match.architecture.ports.SessionVerifier;
import software.ulpgc.match.infrastructure.adapters.http.HttpJsonClient;

import java.util.Optional;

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
