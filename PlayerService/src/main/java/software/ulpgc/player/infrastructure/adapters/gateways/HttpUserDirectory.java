package software.ulpgc.player.infrastructure.adapters.gateways;

import software.ulpgc.player.architecture.domain.exception.ServiceUnavailableException;
import software.ulpgc.player.architecture.ports.UserDirectory;
import software.ulpgc.player.infrastructure.adapters.http.HttpJsonClient;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class HttpUserDirectory implements UserDirectory {
    private final HttpJsonClient register;

    public HttpUserDirectory(HttpJsonClient register) {
        this.register = register;
    }

    @Override
    public boolean exists(String userId) {
        HttpJsonClient.Reply reply = register.get("/api/users/" + URLEncoder.encode(userId, StandardCharsets.UTF_8), null);
        if (reply.ok()) return true;
        if (reply.status() == 404 || reply.status() == 400) return false;
        throw new ServiceUnavailableException("register (HTTP " + reply.status() + ")");
    }
}
