package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.Response;
import software.ulpgc.chess.architecture.domain.exception.GameNotFoundException;
import software.ulpgc.chess.architecture.ports.GameStore;

import java.util.UUID;

public class RetrieveGameOperation implements Operation {
    private final GameStore store;

    public RetrieveGameOperation(GameStore store) {
        this.store = store;
    }

    @Override
    public Output execute(Input input) {
        try {
            String id = UUID.fromString(input.get("id")).toString();
            return Response.json(200, store.load(id));
        } catch (GameNotFoundException e) {
            return Response.error(404, "Game not found");
        } catch (IllegalArgumentException | NullPointerException e) {
            return Response.error(400, "Invalid id");
        }
    }
}