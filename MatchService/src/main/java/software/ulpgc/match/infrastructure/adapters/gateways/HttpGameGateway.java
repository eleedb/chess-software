package software.ulpgc.match.infrastructure.adapters.gateways;

import software.ulpgc.match.architecture.domain.exception.ServiceUnavailableException;
import software.ulpgc.match.architecture.ports.GameGateway;
import software.ulpgc.match.infrastructure.adapters.http.HttpJsonClient;

public class HttpGameGateway implements GameGateway {
    private final HttpJsonClient gameService;

    public HttpGameGateway(HttpJsonClient gameService) {
        this.gameService = gameService;
    }

    @Override
    public String createGame() {
        HttpJsonClient.Reply reply = gameService.post("/api/games", null);
        String id = reply.ok() ? reply.field("id") : null;
        if (id == null) throw new ServiceUnavailableException("game (HTTP " + reply.status() + ")");
        return id;
    }
}
