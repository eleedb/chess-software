package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.Response;
import software.ulpgc.chess.architecture.domain.live.StoredGame;
import software.ulpgc.chess.architecture.ports.GameRepository;

import java.util.Map;
import java.util.UUID;

/** Crea una partida vacía. La llama MatchService cuando empieza un Match. */
public class CreateGameOperation implements Operation {
    private final GameRepository games;

    public CreateGameOperation(GameRepository games) {
        this.games = games;
    }

    @Override
    public Output execute(Input input) {
        String id = UUID.randomUUID().toString();
        games.save(StoredGame.empty(id));
        return Response.created(Map.of("id", id));
    }
}
