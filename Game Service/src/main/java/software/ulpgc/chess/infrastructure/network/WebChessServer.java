package software.ulpgc.chess.infrastructure.network;

import io.javalin.websocket.*;
import software.ulpgc.chess.architecture.application.LiveGameService;
import software.ulpgc.chess.architecture.domain.exception.*;
import software.ulpgc.chess.infrastructure.network.protocol.ClientCommand.LegalCommand;
import software.ulpgc.chess.infrastructure.network.protocol.ClientCommand.MoveCommand;
import software.ulpgc.chess.infrastructure.network.protocol.ClientCommand.ResignCommand;
import software.ulpgc.chess.infrastructure.network.protocol.ClientCommandParser;
import software.ulpgc.chess.infrastructure.network.protocol.ServerMessages;

/**
 * Adaptador de entrada WebSocket para jugar (o mirar) en tiempo real: /ws/{gameId}?token=...
 * Traduce conexiones y mensajes de texto a llamadas a {@link LiveGameService} y sus errores a mensajes "error".
 * El navegador no puede enviar cabeceras en un WebSocket, por eso el token de sesión va en la query.
 */
public class WebChessServer {
    private final LiveGameService liveGames;
    private final LiveGameBroadcaster broadcaster;
    private final ServerMessages messages;
    private final ClientCommandParser parser;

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
        try {
            liveGames.join(gameId(ctx), ctx.sessionId(), ctx.queryParam("token"));
        } catch (UnauthorizedException | SeatTakenException | ServiceUnavailableException e) {
            reject(ctx, e.getMessage());
        } catch (GameNotFoundException e) {
            reject(ctx, "Partida no encontrada.");
        } catch (IllegalStateException e) {
            reject(ctx, "La partida guardada está dañada.");
        }
    }

    private void onMessage(WsMessageContext ctx) {
        try {
            switch (parser.parse(ctx.message())) {
                case MoveCommand move -> liveGames.play(gameId(ctx), ctx.sessionId(), move.from(), move.to(), move.promotion());
                case LegalCommand legal ->
                        ctx.send(messages.legal(legal.from(), liveGames.legalTargets(gameId(ctx), ctx.sessionId(), legal.from())));
                case ResignCommand resign -> liveGames.resign(gameId(ctx), ctx.sessionId());
            }
        } catch (InvalidMoveException | IllegalArgumentException | GameNotFoundException e) {
            ctx.send(messages.error(e.getMessage()));
        }
    }

    private void onClose(WsCloseContext ctx) {
        broadcaster.unregister(ctx);
        liveGames.leave(gameId(ctx), ctx.sessionId());
    }

    private static String gameId(WsContext ctx) {
        return ctx.pathParam("gameId");
    }

    private void reject(WsConnectContext ctx, String reason) {
        ctx.send(messages.error(reason));
        ctx.closeSession();
    }
}
