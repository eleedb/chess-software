package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.Response;
import software.ulpgc.chess.architecture.domain.exception.GameNotFoundException;
import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.service.MoveValidator;
import software.ulpgc.chess.architecture.domain.service.Rule;
import software.ulpgc.chess.architecture.model.*;
import software.ulpgc.chess.architecture.ports.GameCodec;
import software.ulpgc.chess.architecture.ports.GameStore;
import software.ulpgc.chess.architecture.model.Game.*;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class UpdateGameOperation implements Operation {
    private final GameStore store;
    private final GameCodec codec;
    private final ConcurrentHashMap<String, Object> locks = new ConcurrentHashMap<>();


    public UpdateGameOperation(GameStore store, Game game, GameCodec codec) {
        this.store = store;
        this.codec = codec;
    }

    @Override
    public Output execute(Input input) {
        String id;
        try {
            id = UUID.fromString(input.get("id")).toString();
        } catch (RuntimeException e) {
            return Response.error(400, "Invalid id");
        }
        String from = input.get("from"), to = input.get("to"), promotion = input.get("promotion");
        if (from == null || to == null) return Response.error(400, "Missing from/to");
        String uci = (from + to + (promotion == null ? "" : promotion)).toLowerCase();

        synchronized (locks.computeIfAbsent(id, k -> new Object())) {
            try {
                StoredGame stored = codec.decode(store.load(id));
                Game game = stored.replay();
                game.makeMove(Move.fromUci(uci, game.getCurrentTurn()));
                StoredGame updated = stored.withMove(uci);
                String json = codec.encode(updated);
                store.save(id, json);
                return Response.json(200, json);
            } catch (GameNotFoundException e) {
                return Response.error(404, "Game not found");
            } catch (InvalidMoveException | IllegalArgumentException e) {
                return Response.error(400, e.getMessage());
            }
        }
    }
}