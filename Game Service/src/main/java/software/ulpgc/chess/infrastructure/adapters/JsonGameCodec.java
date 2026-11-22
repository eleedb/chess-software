package software.ulpgc.chess.infrastructure.adapters;

import com.google.gson.*;
import software.ulpgc.chess.architecture.model.Color;
import software.ulpgc.chess.architecture.model.StoredGame;
import software.ulpgc.chess.architecture.model.live.EndReason;
import software.ulpgc.chess.architecture.ports.GameCodec;

import java.util.ArrayList;
import java.util.List;

/**
 * Sin estado: la misma instancia la comparten todas las peticiones concurrentes
 * (antes guardaba la partida en un campo y dos peticiones simultáneas podían mezclarse).
 */
public class JsonGameCodec implements GameCodec {
    private final Gson gson = new Gson();

    @Override
    public String encode(StoredGame game) {
        JsonObject root = new JsonObject();
        root.addProperty("id", game.id());
        root.add("moves", encodeMoves(game));
        if (game.endedOffBoard()) {
            root.addProperty("endReason", game.endReason().name());
            if (game.winner() != null) root.addProperty("winner", game.winner().name());
        }
        return gson.toJson(root);
    }

    private static JsonArray encodeMoves(StoredGame game) {
        JsonArray moves = new JsonArray();
        game.moves().forEach(moves::add);
        return moves;
    }

    @Override
    public StoredGame decode(String json) {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            return decode(root);
        } catch (JsonParseException | IllegalStateException | IllegalArgumentException
                 | ClassCastException | NullPointerException e) {
            throw new IllegalStateException("JSON de partida corrupto", e);
        }
    }

    private static StoredGame decode(JsonObject root) {
        String id = root.get("id").getAsString();
        EndReason endReason = root.has("endReason") ? EndReason.valueOf(root.get("endReason").getAsString()) : null;
        Color winner = root.has("winner") ? Color.valueOf(root.get("winner").getAsString()) : null;
        return new StoredGame(id, decodeMoves(root), endReason, winner);
    }

    private static List<String> decodeMoves(JsonObject root) {
        List<String> moves = new ArrayList<>();
        for (JsonElement element : root.getAsJsonArray("moves")) {
            moves.add(element.getAsString());
        }
        return moves;
    }
}
