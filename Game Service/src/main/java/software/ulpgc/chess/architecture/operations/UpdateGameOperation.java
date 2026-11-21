package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.domain.service.MoveValidator;
import software.ulpgc.chess.architecture.domain.service.Rule;
import software.ulpgc.chess.architecture.model.*;
import software.ulpgc.chess.architecture.ports.GameStore;
import software.ulpgc.chess.architecture.model.Game.*;

import java.util.List;

public class UpdateGameOperation implements Operation {
    private final GameStore store;
    private final Game game;

    public UpdateGameOperation(GameStore store, Game game) {
        this.store = store;
        this.game = game;
    }

    @Override
    public Output execute(Input input) {
        return null;
    }
}