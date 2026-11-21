package software.ulpgc.chess.infrastructure.adapters;

import com.google.gson.*;
import org.jetbrains.annotations.NotNull;
import software.ulpgc.chess.architecture.Response;
import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.model.StoredGame;
import software.ulpgc.chess.architecture.ports.GameCodec;

import java.util.ArrayList;
import java.util.List;

public class JsonGameCodec implements GameCodec {
    private final Gson gson = new Gson();
    private StoredGame game;

    @Override
    public String encode(StoredGame game) {
        this.game = game;
        JsonObject root = new JsonObject();
        return encode(root);
    }

    private String encode(JsonObject root) {
        root.addProperty("id", game.id());
        root.add("moves", encodeMoves());
        return gson.toJson(root);
    }

    private JsonArray encodeMoves() {
        JsonArray moves = new JsonArray();
        game.moves().forEach(moves::add);
        return moves;
    }

    @Override
    public StoredGame decode(String json) {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            return decode(root);
        } catch (JsonParseException | IllegalStateException
                 | ClassCastException | NullPointerException e) {
            throw new IllegalStateException("JSON de partida corrupto", e);
        }
    }

    private static StoredGame decode(JsonObject root) {
        String id = root.get("id").getAsString();
        return new StoredGame(id, decodeMoves(root));
    }

    private static List<String> decodeMoves(JsonObject root) {
        List<String> moves = new ArrayList<>();
        for (JsonElement element : root.getAsJsonArray("moves")) {
            moves.add(element.getAsString());
        }
        return moves;
    }
}