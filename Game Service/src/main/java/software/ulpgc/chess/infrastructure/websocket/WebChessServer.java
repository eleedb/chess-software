package software.ulpgc.chess.infrastructure.websocket;

import io.javalin.websocket.WsCloseContext;
import io.javalin.websocket.WsConfig;
import io.javalin.websocket.WsMessageContext;
import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.application.LiveGameService;
import software.ulpgc.chess.architecture.domain.exception.*;
import software.ulpgc.chess.architecture.domain.model.Square;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket entry point /ws/{gameId} to play or watch a live game. Messages from the frontend:
 * "AUTH token" (always the first one; the token does not go in the URL so that it is not written to the logs),
 * "MOVE e7 e8 [Q]", "LEGAL e2" and "RESIGN".
 */
public class WebChessServer {
    private final LiveGameService liveGames;
    private final Operation addMove;
    private final LiveGameBroadcaster broadcaster;
    private final ServerMessages messages;
    private final Set<String> authenticated = ConcurrentHashMap.newKeySet();

    public WebChessServer(LiveGameService liveGames, Operation addMove, LiveGameBroadcaster broadcaster,
                          ServerMessages messages) {
        this.liveGames = liveGames;
        this.addMove = addMove;
        this.broadcaster = broadcaster;
        this.messages = messages;
    }

    public void configure(WsConfig ws) {
        ws.onConnect(ctx -> {
            ctx.enableAutomaticPings();
            broadcaster.register(ctx);
        });
        ws.onMessage(this::onMessage);
        ws.onClose(this::onClose);
    }

    private void onMessage(WsMessageContext ctx) {
        String[] command = ctx.message().trim().split("\\s+");
        String gameId = ctx.pathParam("gameId"), participant = ctx.sessionId();
        if (command[0].equals("AUTH")) {
            onAuthMessage(ctx, command, gameId);
            return;
        }
        if (!authenticated.contains(participant)) {
            ctx.send(messages.error("Identify yourself first with AUTH <token>."));
            return;
        }
        try {
            switch (command[0]) {
                case "MOVE" -> move(ctx, gameId, command);
                case "LEGAL" -> {
                    onLegalMessage(ctx, command, gameId, participant);
                }
                case "RESIGN" -> liveGames.resign(gameId, participant);
                default -> throw new IllegalArgumentException("Unknown command.");
            }
        } catch (InvalidMoveException | IllegalArgumentException e) {
            ctx.send(messages.error(e.getMessage()));
        }
    }

    private void onLegalMessage(WsMessageContext ctx, String[] command, String gameId, String participant) {
        if (command.length < 2) throw new IllegalArgumentException("Usage: LEGAL <square>.");
        Square from = Square.from(command[1]);
        ctx.send(messages.legal(from, liveGames.legalTargets(gameId, participant, from)));
    }

    private void onAuthMessage(WsMessageContext ctx, String[] command, String gameId) {
        if (command.length < 2) ctx.send(messages.error("Usage: AUTH <token>."));
        else authenticate(ctx, gameId, command[1]);
    }

    private void authenticate(WsMessageContext ctx, String gameId, String token) {
        try {
            liveGames.join(gameId, ctx.sessionId(), token);
            authenticated.add(ctx.sessionId());
        } catch (UnauthorizedException | GameNotFoundException | SeatTakenException | ServiceUnavailableException e) {
            ctx.send(messages.error(e.getMessage()));
            ctx.closeSession();
        }
    }

    private void onClose(WsCloseContext ctx) {
        broadcaster.unregister(ctx);
        if (authenticated.remove(ctx.sessionId())) liveGames.leave(ctx.pathParam("gameId"), ctx.sessionId());
    }

    /** If the move is valid, the new state reaches everyone through the broadcaster; if not, only its author is told. */
    private void move(WsMessageContext ctx, String gameId, String[] command) {
        if (command.length < 3) throw new IllegalArgumentException("Usage: MOVE <from> <to> [promotion].");
        Map<String, String> input = createInput(ctx, gameId, command);
        if (command.length > 3) input.put("promotion", command[3]);
        Operation.Output output = addMove.execute(input::get);
        if (output.status() != 200 && output.body() instanceof Map<?, ?> body)
            ctx.send(messages.error(String.valueOf(body.get("error"))));
    }

    private static HashMap<String, String> createInput(WsMessageContext ctx, String gameId, String[] command) {
        return new HashMap<>(Map.of(
                "id", gameId, "participant", ctx.sessionId(), "from", command[1], "to", command[2]));
    }
}
