package software.ulpgc.chess.infrastructure.adapters.gateways;

import software.ulpgc.chess.architecture.domain.exception.ServiceUnavailableException;
import software.ulpgc.chess.architecture.model.live.Players;
import software.ulpgc.chess.architecture.ports.MatchDirectory;
import software.ulpgc.chess.infrastructure.adapters.http.HttpJsonClient;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/** Pregunta a MatchService (GET /api/matches/by-game/{gameId}) quién juega una partida. */
public class HttpMatchDirectory implements MatchDirectory {
    private final HttpJsonClient matchService;

    public HttpMatchDirectory(HttpJsonClient matchService) {
        this.matchService = matchService;
    }

    @Override
    public Optional<Players> playersOf(String gameId) {
        HttpJsonClient.Reply reply = matchService.get(
                "/api/matches/by-game/" + URLEncoder.encode(gameId, StandardCharsets.UTF_8), null);
        if (reply.status() == 404) return Optional.empty();
        String white = reply.field("whitePlayerId"), black = reply.field("blackPlayerId");
        if (!reply.ok() || white == null || black == null)
            throw new ServiceUnavailableException("match (HTTP " + reply.status() + ")");
        return Optional.of(new Players(white, black));
    }
}
