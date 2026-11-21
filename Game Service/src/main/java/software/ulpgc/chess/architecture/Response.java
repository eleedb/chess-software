package software.ulpgc.chess.architecture;

import java.nio.charset.StandardCharsets;

public record Response(int status, byte[] result) implements Operation.Output {
    public static Response json(int status, String json) {
        return new Response(status, json.getBytes(StandardCharsets.UTF_8));
    }
    public static Response error(int status, String message) {
        String safe = message == null ? "" : message.replace("\\", "\\\\").replace("\"", "\\\"");
        return json(status, "{\"error\":\"" + safe + "\"}");
    }
}