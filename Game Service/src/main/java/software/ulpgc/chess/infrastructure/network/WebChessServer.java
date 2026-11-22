package software.ulpgc.chess.infrastructure.network;

import io.javalin.websocket.*;
import software.ulpgc.chess.architecture.application.LiveGameService;
import software.ulpgc.chess.architecture.domain.exception.*;
import software.ulpgc.chess.infrastructure.network.protocol.ClientCommand;
import software.ulpgc.chess.infrastructure.network.protocol.ClientCommand.AuthCommand;
import software.ulpgc.chess.infrastructure.network.protocol.ClientCommand.LegalCommand;
import software.ulpgc.chess.infrastructure.network.protocol.ClientCommand.MoveCommand;
import software.ulpgc.chess.infrastructure.network.protocol.ClientCommand.ResignCommand;
import software.ulpgc.chess.infrastructure.network.protocol.ClientCommandParser;
import software.ulpgc.chess.infrastructure.network.protocol.ServerMessages;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Adaptador de entrada WebSocket para jugar (o mirar) en tiempo real: /ws/{gameId}.
 * El primer mensaje del cliente debe ser "AUTH &lt;token&gt;"; hasta entonces no entra en la partida.
 * El token no va en la URL para que no quede escrito en los logs de nginx.
 * Traduce los mensajes de texto a llamadas a {@link LiveGameService} y sus errores a mensajes "error".
 */
public class WebChessServer {
    private final LiveGameService liveGames;
    private final LiveGameBroadcaster broadcaster;
    private final ServerMessages messages;
    private final ClientCommandParser parser;
    private final Set<String> authenticated = ConcurrentHashMap.newKeySet();

    public WebChessServer(LiveGameService liveGames, LiveGameBroadcaster broadcaster,
                          ServerMessages messages, ClientCommandParser parser) {
        this.liveGames = liveGames;
        this.broadcaster = broadcaster;
        this.messages = messages;
        this.parser = parser;
    }

    /** Registra los manejadores en la ruta WebSocket de Javalin. */
    public void configure(WsConfig ws) {
        ws.onConnect(this::onConnect);
        ws.onMessage(this::onMessage);
        ws.onClose(this::onClose);
    }

    private void onConnect(WsConnectContext ctx) {
        ctx.enableAutomaticPings();
        broadcaster.register(ctx);
    }

    private void onMessage(WsMessageContext ctx) {
        try {
            ClientCommand command = parser.parse(ctx.message());
            if (command instanceof AuthCommand auth) {
                authenticate(ctx, auth.token());
                return;
            }
            if (!authenticated.contains(ctx.sessionId())) {
                ctx.send(messages.error("Primero identifícate con AUTH <token>."));
                return;
            }
            switch (command) {
                case MoveCommand move -> liveGames.play(gameId(ctx), ctx.sessionId(), move.from(), move.to(), move.promotion());
                case LegalCommand legal ->
                        ctx.send(messages.legal(legal.from(), liveGames.legalTargets(gameId(ctx), ctx.sessionId(), legal.from())));
                case ResignCommand resign -> liveGames.resign(gameId(ctx), ctx.sessionId());
                case AuthCommand auth -> { /* tratado arriba */ }
            }
        } catch (InvalidMoveException | IllegalArgumentException | GameNotFoundException e) {
            ctx.send(messages.error(e.getMessage()));
        }
    }

    private void authenticate(WsMessageContext ctx, String token) {
        if (!authenticated.add(ctx.sessionId())) {
            ctx.send(messages.error("Ya estás dentro de la partida."));
            return;
        }
        try {
            liveGames.join(gameId(ctx), ctx.sessionId(), token);
        } catch (UnauthorizedException | SeatTakenException | ServiceUnavailableException e) {
            reject(ctx, e.getMessage());
        } catch (GameNotFoundException e) {
            reject(ctx, "Partida no encontrada.");
        } catch (IllegalStateException e) {
            reject(ctx, "La partida guardada está dañada.");
        }
    }

    private void onClose(WsCloseContext ctx) {
        broadcaster.unregister(ctx);
        if (authenticated.remove(ctx.sessionId())) liveGames.leave(gameId(ctx), ctx.sessionId());
    }

    private static String gameId(WsContext ctx) {
        return ctx.pathParam("gameId");
    }

    private void reject(WsContext ctx, String reason) {
        authenticated.remove(ctx.sessionId());
        ctx.send(messages.error(reason));
        ctx.closeSession();
    }
}
