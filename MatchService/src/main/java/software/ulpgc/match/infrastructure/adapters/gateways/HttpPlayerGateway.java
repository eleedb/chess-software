package software.ulpgc.match.infrastructure.adapters.gateways;

import software.ulpgc.match.architecture.domain.exception.ServiceUnavailableException;
import software.ulpgc.match.architecture.ports.PlayerGateway;
import software.ulpgc.match.infrastructure.adapters.http.HttpJsonClient;

public class HttpPlayerGateway implements PlayerGateway {
    private final HttpJsonClient playerService;

    public HttpPlayerGateway(HttpJsonClient playerService) {
        this.playerService = playerService;
    }

    @Override
    public void ensurePlayer(String userId) {
        if (!playerService.put("/api/players/" + userId).ok()) throw new ServiceUnavailableException("player");
    }
}
