package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.Response;
import software.ulpgc.chess.architecture.domain.live.StoredGame;
import software.ulpgc.chess.architecture.ports.GameRepository;

import java.util.Optional;
import java.util.UUID;

/** GET /api/games/{id}: la partida guardada. */
public class RetrieveGameOperation implements Operation {
    private final GameRepository games;

    public RetrieveGameOperation(GameRepository games) {
        this.games = games;
    }

    @Override
    public Output execute(Input input) {
        try {
            Optional<StoredGame> game = games.load(UUID.fromString(input.get("id")).toString());
            if (game.isEmpty()) return Response.error(404, "Partida no encontrada");
            return Response.ok(game.get());
        } catch (IllegalArgumentException e) {
            return Response.error(400, "Id de partida no válido");
        }
    }
}
