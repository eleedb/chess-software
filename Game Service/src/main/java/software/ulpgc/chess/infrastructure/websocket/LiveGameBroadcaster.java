package software.ulpgc.chess.infrastructure.websocket;

import io.javalin.websocket.WsContext;
import software.ulpgc.chess.architecture.domain.model.Color;
import software.ulpgc.chess.architecture.domain.live.LiveGame;
import software.ulpgc.chess.architecture.ports.LiveGameNotifier;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Implements the game notifications by sending messages through the open WebSocket connections. */
public class LiveGameBroadcaster implements LiveGameNotifier {
    private final Map<String, WsContext> connections = new ConcurrentHashMap<>();
    private final ServerMessages messages;

    public LiveGameBroadcaster(ServerMessages messages) {
        this.messages = messages;
    }

    public void register(WsContext connection) {
        connections.put(connection.sessionId(), connection);
    }

    public void unregister(WsContext connection) {
        connections.remove(connection.sessionId());
    }

    @Override
    public void joined(String participantId, Optional<Color> color) {
        send(participantId, messages.joined(color));
    }

    @Override
    public void stateChanged(LiveGame game) {
        String state = messages.state(game);
        for (String participant : game.participants()) send(participant, state);
    }

    private void send(String participantId, String message) {
        WsContext connection = connections.get(participantId);
        if (connection == null) return; // it has just disconnected
        try {
            connection.send(message);
        } catch (RuntimeException closedMeanwhile) {
            // the next notification will no longer find it
        }
    }
}
