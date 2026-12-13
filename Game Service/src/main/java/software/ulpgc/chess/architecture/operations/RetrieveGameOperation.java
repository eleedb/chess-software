package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.Response;
import software.ulpgc.chess.architecture.ports.GameRepository;

public class RetrieveGameOperation implements Operation {
    private final GameRepository games;

    public RetrieveGameOperation(GameRepository games) {
        this.games = games;
    }

    @Override
    public Output execute(Input input) {
        return games.load(input.get("id"))
                .<Output>map(Response::ok)
                .orElse(Response.error(404, "Partida no encontrada"));
    }
}
