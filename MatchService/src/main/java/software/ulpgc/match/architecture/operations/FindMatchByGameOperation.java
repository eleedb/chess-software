package software.ulpgc.match.architecture.operations;

import software.ulpgc.match.architecture.Operation;
import software.ulpgc.match.architecture.Response;
import software.ulpgc.match.architecture.ports.MatchRepository;

/** Qué jugadores juegan una partida de GameService. La usa GameService para sentar a cada uno en su color. */
public class FindMatchByGameOperation implements Operation {
    private final MatchRepository matches;

    public FindMatchByGameOperation(MatchRepository matches) {
        this.matches = matches;
    }

    @Override
    public Output execute(Input input) {
        return matches.findByGame(input.get("gameId"))
                .<Output>map(Response::ok)
                .orElse(Response.error(404, "No hay ninguna partida con ese gameId"));
    }
}
