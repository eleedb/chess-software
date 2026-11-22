package software.ulpgc.match.architecture.operations;

import software.ulpgc.match.architecture.Operation;
import software.ulpgc.match.architecture.Response;
import software.ulpgc.match.architecture.ports.MatchRepository;

/** GET /api/matches/by-game/{gameId}: qué Match (y por tanto qué jugadores) corresponde a una partida. */
public class FindMatchByGameOperation implements Operation {
    private final MatchRepository matches;

    public FindMatchByGameOperation(MatchRepository matches) {
        this.matches = matches;
    }

    @Override
    public Output execute(Input input) {
        String gameId = input.get("gameId");
        if (gameId == null) return Response.error(400, "Falta gameId");
        return matches.findByGame(gameId)
                .<Output>map(m -> Response.ok(MatchView.of(m)))
                .orElseGet(() -> Response.error(404, "No hay ninguna partida con ese gameId"));
    }
}
