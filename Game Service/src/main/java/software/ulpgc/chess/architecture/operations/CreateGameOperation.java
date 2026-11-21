package software.ulpgc.chess.architecture.operations;

import com.google.gson.Gson;
import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.Response;
import software.ulpgc.chess.architecture.model.StoredGame;
import software.ulpgc.chess.architecture.ports.GameCodec;
import software.ulpgc.chess.architecture.ports.GameStore;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class CreateGameOperation implements Operation {
    private final GameStore store;
    private final GameCodec codec;

    public CreateGameOperation(GameStore store, GameCodec codec) {
        this.store = store;
        this.codec = codec;
    }

    @Override
    public Output execute(Input input) {
        String id = UUID.randomUUID().toString();
        store.save(id, codec.encode(new StoredGame(id, List.of())));
        return Response.json(201, new Gson().toJson(Map.of("id", id)));
    }
}