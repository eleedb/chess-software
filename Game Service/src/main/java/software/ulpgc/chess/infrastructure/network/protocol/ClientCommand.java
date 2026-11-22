package software.ulpgc.chess.infrastructure.network.protocol;

import software.ulpgc.chess.architecture.model.PieceType;
import software.ulpgc.chess.architecture.model.Square;

/** Comandos que el navegador envía por el WebSocket. */
public sealed interface ClientCommand {
    /**
     * AUTH &lt;token&gt; — primer mensaje obligatorio: identifica al usuario con su token de sesión.
     * Va en un mensaje y no en la URL para que el token no quede escrito en los logs de nginx.
     */
    record AuthCommand(String token) implements ClientCommand {}

    /** MOVE &lt;origen&gt; &lt;destino&gt; [promoción] */
    record MoveCommand(Square from, Square to, PieceType promotion) implements ClientCommand {}

    /** LEGAL &lt;casilla&gt; */
    record LegalCommand(Square from) implements ClientCommand {}

    /** RESIGN */
    record ResignCommand() implements ClientCommand {}
}
