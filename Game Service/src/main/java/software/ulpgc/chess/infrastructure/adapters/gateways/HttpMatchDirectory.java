package software.ulpgc.chess.infrastructure.adapters.gateways;

import software.ulpgc.chess.architecture.domain.exception.ServiceUnavailableException;
import software.ulpgc.chess.architecture.domain.live.Players;
import software.ulpgc.chess.architecture.ports.MatchDirectory;
import software.ulpgc.chess.infrastructure.adapters.http.HttpJsonClient;

import java.util.Optional;

/** Pregunta a MatchService quién juega una partida. */
public class HttpMatchDirectory implements MatchDirectory {
    private final HttpJsonClient matchService;

    public HttpMatchDirectory(HttpJsonClient matchService) {
        this.matchService = matchService;
    }

    @Override
    public Optional<Players> playersOf(String gameId) {
        HttpJsonClient.Reply reply = matchService.get("/api/matches/by-game/" + gameId);
        if (reply.status() == 404) return Optional.empty();
        if (!reply.ok()) throw new ServiceUnavailableException("match");
        return Optional.of(new Players(reply.field("whitePlayerId"), reply.field("blackPlayerId")));
    }
}
