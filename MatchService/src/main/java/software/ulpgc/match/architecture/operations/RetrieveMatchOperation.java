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
        String id = input.get("id");
        if (id == null) return Response.error(400, "Falta id");
        return matches.findById(id)
                .<Output>map(m -> Response.ok(MatchView.of(m)))
                .orElseGet(() -> Response.error(404, "Partida no encontrada"));
    }
}
