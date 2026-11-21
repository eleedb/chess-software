package software.ulpgc.chess.architecture;

import com.google.gson.Gson;

import java.nio.charset.StandardCharsets;
import java.util.Map;

public record Response(int status, byte[] result) implements Operation.Output {
    private static final Gson GSON = new Gson();

    public static Response json(int status, String json) {
        return new Response(status, json.getBytes(StandardCharsets.UTF_8));
    }

    public static Response error(int status, String message) {
        return json(status, GSON.toJson(Map.of("error", message == null ? "" : message)));
    }
}