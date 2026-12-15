package software.ulpgc.frontend.infrastructure.http;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import software.ulpgc.frontend.architecture.model.GameState;
import software.ulpgc.frontend.architecture.model.Side;
import software.ulpgc.frontend.architecture.ports.GameConnection;
import software.ulpgc.frontend.architecture.ports.GameListener;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/**
 * Una partida en vivo por WebSocket. Se envían textos ("MOVE e2 e4") y se reciben mensajes JSON:
 * "joined", "state", "legal" y "error".
 */
class WebSocketGameConnection implements GameConnection, WebSocket.Listener {
    private record Legal(String from, List<String> to) {
    }

    private final GameListener listener;
    private final Gson gson = new Gson();
    private final StringBuilder received = new StringBuilder();
    /** La última operación: cada envío espera a que termine el anterior. */
    private CompletableFuture<WebSocket> last;
    private volatile boolean closed;

    WebSocketGameConnection(HttpClient client, URI uri, String token, GameListener listener) {
        this.listener = listener;
        last = client.newWebSocketBuilder().buildAsync(uri, this);
        last.whenComplete((socket, error) -> {
            if (error != null) disconnected();
        });
        send("AUTH " + token); // el token no va en la URL: así no queda en los logs
    }

    @Override
    public void askLegalMoves(String from) {
        send("LEGAL " + from);
    }

    @Override
    public void move(String from, String to, String promotion) {
        send("MOVE " + from + " " + to + (promotion == null ? "" : " " + promotion));
    }

    @Override
    public void resign() {
        send("RESIGN");
    }

    @Override
    public synchronized void close() {
        closed = true;
        last = last.thenCompose(socket -> socket.sendClose(WebSocket.NORMAL_CLOSURE, ""));
    }

    private synchronized void send(String message) {
        last = last.thenCompose(socket -> socket.sendText(message, true));
    }

    // ---------- Lo que llega del servidor ----------

    /** Un mensaje largo puede llegar en varios trozos. */
    @Override
    public CompletionStage<?> onText(WebSocket socket, CharSequence data, boolean isLast) {
        received.append(data);
        if (isLast) {
            String message = received.toString();
            received.setLength(0);
            if (!closed) read(message);
        }
        socket.request(1);
        return null;
    }

    private void read(String message) {
        JsonObject json = gson.fromJson(message, JsonObject.class);
        switch (json.get("type").getAsString()) {
            case "joined" -> listener.onJoined(sideOf(json.get("role").getAsString()));
            case "state" -> listener.onState(gson.fromJson(json, GameState.class));
            case "legal" -> {
                Legal legal = gson.fromJson(json, Legal.class);
                listener.onLegalMoves(legal.from(), legal.to());
            }
            case "error" -> listener.onError(json.get("message").getAsString());
        }
    }

    private static Side sideOf(String role) {
        return role.equals("SPECTATOR") ? null : Side.valueOf(role);
    }

    @Override
    public CompletionStage<?> onClose(WebSocket socket, int statusCode, String reason) {
        disconnected();
        return null;
    }

    @Override
    public void onError(WebSocket socket, Throwable error) {
        disconnected();
    }

    private void disconnected() {
        if (!closed) listener.onDisconnected();
    }
}
