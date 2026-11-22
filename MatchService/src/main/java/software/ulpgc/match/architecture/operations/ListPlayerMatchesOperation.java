package software.ulpgc.match.architecture.operations;

import software.ulpgc.match.architecture.Operation;
import software.ulpgc.match.architecture.Response;
import software.ulpgc.match.architecture.ports.MatchRepository;

/** Historial de partidas de un jugador: GET /api/matches?playerId=... */
public class ListPlayerMatchesOperation implements Operation {
    private final MatchRepository matches;

    public ListPlayerMatchesOperation(MatchRepository matches) {
        this.matches = matches;
    }

    @Override
    public Output execute(Input input) {
        String playerId = input.get("playerId");
        if (playerId == null || playerId.isBlank()) return Response.error(400, "Falta playerId");
        return Response.ok(matches.findByPlayer(playerId).stream().map(MatchView::of).toList());
    }
}
