package software.ulpgc.match.architecture.operations;

import software.ulpgc.match.architecture.model.Match;

import java.util.Map;

/** Representación de una partida (relación) en las respuestas. */
final class MatchView {
    private MatchView() {}

    static Map<String, String> of(Match match) {
        return Map.of(
                "id", match.id(),
                "whitePlayerId", match.whitePlayerId(),
                "blackPlayerId", match.blackPlayerId(),
                "gameId", match.gameId(),
                "createdAt", match.createdAt().toString());
    }
}
