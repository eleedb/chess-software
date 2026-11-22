package software.ulpgc.register.infrastructure.adapters.gateways;

import software.ulpgc.register.architecture.domain.exception.CredentialsRejectedException;
import software.ulpgc.register.architecture.domain.exception.ServiceUnavailableException;
import software.ulpgc.register.architecture.ports.CredentialsGateway;
import software.ulpgc.register.infrastructure.adapters.http.HttpJsonClient;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Implementa el puerto llamando a las rutas internas del AuthenticationService. */
public class HttpCredentialsGateway implements CredentialsGateway {
    private final HttpJsonClient auth;

    public HttpCredentialsGateway(HttpJsonClient auth) {
        this.auth = auth;
    }

    @Override
    public void register(String userId, String username, String email, String password) {
        HttpJsonClient.Reply reply = auth.post("/internal/credentials", Map.of(
                "userId", userId, "username", username, "email", email, "password", password));
        if (reply.ok()) return;
        if (reply.status() == 400 || reply.status() == 409)
            throw new CredentialsRejectedException(reply.field("error"));
        throw new ServiceUnavailableException("authentication (HTTP " + reply.status() + ")");
    }

    @Override
    public void remove(String userId) {
        HttpJsonClient.Reply reply = auth.delete("/internal/credentials/" + URLEncoder.encode(userId, StandardCharsets.UTF_8));
        if (reply.ok() || reply.status() == 404) return;
        throw new ServiceUnavailableException("authentication (HTTP " + reply.status() + ")");
    }
}
