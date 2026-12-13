package software.ulpgc.player.infrastructure.adapters.gateways;

import software.ulpgc.player.architecture.domain.exception.ServiceUnavailableException;
import software.ulpgc.player.architecture.ports.UserDirectory;
import software.ulpgc.player.infrastructure.adapters.http.HttpJsonClient;

public class HttpUserDirectory implements UserDirectory {
    private final HttpJsonClient register;

    public HttpUserDirectory(HttpJsonClient register) {
        this.register = register;
    }

    @Override
    public boolean exists(String userId) {
        HttpJsonClient.Reply reply = register.get("/api/users/" + userId);
        if (reply.status() == 404) return false;
        if (!reply.ok()) throw new ServiceUnavailableException("register");
        return true;
    }
}
