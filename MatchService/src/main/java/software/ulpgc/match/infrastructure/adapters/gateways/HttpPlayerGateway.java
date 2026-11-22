package software.ulpgc.match.infrastructure.adapters.gateways;

import software.ulpgc.match.architecture.domain.exception.PlayerNotEligibleException;
import software.ulpgc.match.architecture.domain.exception.ServiceUnavailableException;
import software.ulpgc.match.architecture.ports.PlayerGateway;
import software.ulpgc.match.infrastructure.adapters.http.HttpJsonClient;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class HttpPlayerGateway implements PlayerGateway {
    private final HttpJsonClient playerService;

    public HttpPlayerGateway(HttpJsonClient playerService) {
        this.playerService = playerService;
    }

    @Override
    public void ensurePlayer(String userId) {
        HttpJsonClient.Reply reply = playerService.put("/api/players/" + URLEncoder.encode(userId, StandardCharsets.UTF_8), null);
        if (reply.ok()) return;
        if (reply.status() == 404 || reply.status() == 400) throw new PlayerNotEligibleException(userId);
        throw new ServiceUnavailableException("player (HTTP " + reply.status() + ")");
    }
}
