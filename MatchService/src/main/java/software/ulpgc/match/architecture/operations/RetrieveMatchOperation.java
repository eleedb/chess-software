package software.ulpgc.match.architecture.operations;

import software.ulpgc.match.architecture.Operation;
import software.ulpgc.match.architecture.Response;
import software.ulpgc.match.architecture.ports.MatchRepository;

public class RetrieveMatchOperation implements Operation {
    private final MatchRepository matches;

    public RetrieveMatchOperation(MatchRepository matches) {
        this.matches = matches;
    }

    @Override
    public Output execute(Input input) {
        return matches.findById(input.get("id"))
                .<Output>map(Response::ok)
                .orElse(Response.error(404, "Partida no encontrada"));
    }
}
