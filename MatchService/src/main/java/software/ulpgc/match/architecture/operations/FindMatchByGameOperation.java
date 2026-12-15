package software.ulpgc.match.architecture.operations;

import software.ulpgc.match.architecture.Operation;
import software.ulpgc.match.architecture.Response;
import software.ulpgc.match.architecture.ports.MatchRepository;

/** Which players play a GameService game. GameService uses it to seat each one in their color. */
public class FindMatchByGameOperation implements Operation {
    private final MatchRepository matches;

    public FindMatchByGameOperation(MatchRepository matches) {
        this.matches = matches;
    }

    @Override
    public Output execute(Input input) {
        return matches.findByGame(input.get("gameId"))
                .<Output>map(Response::ok)
                .orElse(Response.error(404, "There is no match with that gameId"));
    }
}
