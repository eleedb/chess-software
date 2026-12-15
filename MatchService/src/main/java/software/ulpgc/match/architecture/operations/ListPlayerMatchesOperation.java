package software.ulpgc.match.architecture.operations;

import software.ulpgc.match.architecture.Operation;
import software.ulpgc.match.architecture.Response;
import software.ulpgc.match.architecture.ports.MatchRepository;

/** A player's game history. */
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
