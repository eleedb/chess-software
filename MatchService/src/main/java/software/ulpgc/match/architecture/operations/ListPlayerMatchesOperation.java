package software.ulpgc.match.architecture.operations;

import software.ulpgc.match.architecture.Operation;
import software.ulpgc.match.architecture.Response;
import software.ulpgc.match.architecture.ports.MatchRepository;

/** Historial de partidas de un jugador. */
public class ListPlayerMatchesOperation implements Operation {
    private final MatchRepository matches;

    public ListPlayerMatchesOperation(MatchRepository matches) {
        this.matches = matches;
    }

    @Override
    public Output execute(Input input) {
        return Response.ok(matches.findByPlayer(input.get("playerId")));
    }
}
