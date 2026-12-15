package software.ulpgc.register.infrastructure.adapters.gateways;

import software.ulpgc.register.architecture.domain.exception.ServiceUnavailableException;
import software.ulpgc.register.architecture.ports.SessionVerifier;
import software.ulpgc.register.infrastructure.adapters.http.HttpJsonClient;

import java.util.Optional;

/** Asks AuthenticationService who a token belongs to. */
public class HttpSessionVerifier implements SessionVerifier {
    private final HttpJsonClient auth;

    public HttpSessionVerifier(HttpJsonClient auth) {
        this.auth = auth;
    }

    @Override
    public Optional<String> userIdOf(String sessionToken) {
        if (sessionToken == null) return Optional.empty();
        HttpJsonClient.Reply reply = auth.get("/api/auth/session", sessionToken);
        if (reply.status() == 401) return Optional.empty();
        if (!reply.ok()) throw new ServiceUnavailableException("authentication");
        return Optional.of(reply.field("userId"));
    }
}
