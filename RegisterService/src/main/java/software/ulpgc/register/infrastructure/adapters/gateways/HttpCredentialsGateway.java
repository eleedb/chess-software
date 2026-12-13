package software.ulpgc.register.infrastructure.adapters.gateways;

import software.ulpgc.register.architecture.domain.exception.CredentialsRejectedException;
import software.ulpgc.register.architecture.domain.exception.ServiceUnavailableException;
import software.ulpgc.register.architecture.ports.CredentialsGateway;
import software.ulpgc.register.infrastructure.adapters.http.HttpJsonClient;

import java.util.Map;

/** Llama a las rutas internas de AuthenticationService. */
public class HttpCredentialsGateway implements CredentialsGateway {
    private final HttpJsonClient auth;

    public HttpCredentialsGateway(HttpJsonClient auth) {
        this.auth = auth;
    }

    @Override
    public void register(String userId, String username, String email, String password) {
        HttpJsonClient.Reply reply = auth.post("/internal/credentials", Map.of(
                "userId", userId, "username", username, "email", email, "password", password));
        if (reply.status() == 400) throw new CredentialsRejectedException(reply.field("error"));
        if (!reply.ok()) throw new ServiceUnavailableException("authentication");
    }

    @Override
    public void remove(String userId) {
        if (!auth.delete("/internal/credentials/" + userId).ok()) throw new ServiceUnavailableException("authentication");
    }
}
