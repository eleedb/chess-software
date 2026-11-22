package software.ulpgc.chess.infrastructure.network;

import io.javalin.websocket.WsContext;
import software.ulpgc.chess.architecture.model.Color;
import software.ulpgc.chess.architecture.model.live.LiveGame;
import software.ulpgc.chess.architecture.ports.LiveGameNotifier;
import software.ulpgc.chess.infrastructure.network.protocol.ServerMessages;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Implementa el puerto de notificación sobre WebSockets: conoce las conexiones abiertas y les envía mensajes. */
public class LiveGameBroadcaster implements LiveGameNotifier {
    private final Map<String, WsContext> connections = new ConcurrentHashMap<>();
    private final ServerMessages messages;

    public LiveGameBroadcaster(ServerMessages messages) {
        this.messages = messages;
    }

    public void register(WsContext ctx) {
        connections.put(ctx.sessionId(), ctx);
    }

    public void unregister(WsContext ctx) {
        connections.remove(ctx.sessionId());
    }

    @Override
    public void joined(String participantId, Optional<Color> color, LiveGame game) {
        send(participantId, messages.joined(color));
    }

    @Override
    public void stateChanged(LiveGame game) {
        String json = messages.state(game);
        for (String participant : game.participants()) send(participant, json);
    }

    private void send(String participantId, String json) {
        WsContext ctx = connections.get(participantId);
        if (ctx == null) return;
        try { ctx.send(json); } catch (RuntimeException ignored) { /* conexión ya cerrada */ }
    }
}
