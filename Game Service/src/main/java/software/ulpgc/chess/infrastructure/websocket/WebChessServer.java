package software.ulpgc.chess.infrastructure.websocket;

import io.javalin.websocket.WsCloseContext;
import io.javalin.websocket.WsConfig;
import io.javalin.websocket.WsMessageContext;
import software.ulpgc.chess.architecture.application.LiveGameService;
import software.ulpgc.chess.architecture.domain.exception.*;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.model.PieceType;
import software.ulpgc.chess.architecture.domain.model.Square;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Entrada WebSocket /ws/{gameId} para jugar o mirar una partida en vivo. Mensajes del frontend:
 * "AUTH token" (siempre el primero; el token no va en la URL para que no quede en los logs),
 * "MOVE e7 e8 [Q]", "LEGAL e2" y "RESIGN".
 */
public class WebChessServer {
    private final LiveGameService liveGames;
    private final LiveGameBroadcaster broadcaster;
    private final ServerMessages messages;
    private final Set<String> authenticated = ConcurrentHashMap.newKeySet();

    public WebChessServer(LiveGameService liveGames, LiveGameBroadcaster broadcaster, ServerMessages messages) {
        this.liveGames = liveGames;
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
            if (command.length < 2) ctx.send(messages.error("Uso: AUTH <token>."));
            else authenticate(ctx, gameId, command[1]);
            return;
        }
        if (!authenticated.contains(participant)) {
            ctx.send(messages.error("Primero identifícate con AUTH <token>."));
            return;
        }
        try {
            switch (command[0]) {
                case "MOVE" -> liveGames.play(gameId, participant, moveOf(command));
                case "LEGAL" -> {
                    if (command.length < 2) throw new IllegalArgumentException("Uso: LEGAL <casilla>.");
                    Square from = Square.from(command[1]);
                    ctx.send(messages.legal(from, liveGames.legalTargets(gameId, participant, from)));
                }
                case "RESIGN" -> liveGames.resign(gameId, participant);
                default -> throw new IllegalArgumentException("Comando desconocido.");
            }
        } catch (InvalidMoveException | IllegalArgumentException e) {
            ctx.send(messages.error(e.getMessage()));
        }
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

    private static Move moveOf(String[] command) {
        if (command.length < 3) throw new IllegalArgumentException("Uso: MOVE <origen> <destino> [promoción].");
        PieceType promotion = command.length > 3 ? PieceType.fromSymbol(command[3].charAt(0)) : null;
        return new Move(Square.from(command[1]), Square.from(command[2]), promotion);
    }
}
