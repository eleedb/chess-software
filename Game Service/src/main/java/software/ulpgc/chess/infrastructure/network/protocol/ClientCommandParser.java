package software.ulpgc.chess.infrastructure.network.protocol;

import software.ulpgc.chess.architecture.model.PieceType;
import software.ulpgc.chess.architecture.model.Square;
import software.ulpgc.chess.infrastructure.network.protocol.ClientCommand.AuthCommand;
import software.ulpgc.chess.infrastructure.network.protocol.ClientCommand.LegalCommand;
import software.ulpgc.chess.infrastructure.network.protocol.ClientCommand.MoveCommand;
import software.ulpgc.chess.infrastructure.network.protocol.ClientCommand.ResignCommand;

import java.util.Locale;

/** Traduce los mensajes de texto del cliente a comandos. Lanza IllegalArgumentException si no son válidos. */
public class ClientCommandParser {

    public ClientCommand parse(String message) {
        String[] parts = message.trim().split("\\s+");
        return switch (parts[0].toUpperCase(Locale.ROOT)) {
            case "AUTH" -> auth(parts);
            case "MOVE" -> move(parts);
            case "LEGAL" -> legal(parts);
            case "RESIGN" -> new ResignCommand();
            default -> throw new IllegalArgumentException("Comando desconocido.");
        };
    }

    private static AuthCommand auth(String[] parts) {
        if (parts.length < 2) throw new IllegalArgumentException("Uso: AUTH <token>");
        return new AuthCommand(parts[1]);
    }

    private static MoveCommand move(String[] parts) {
        if (parts.length < 3) throw new IllegalArgumentException("Uso: MOVE <origen> <destino> [promoción]");
        return new MoveCommand(Square.from(parts[1]), Square.from(parts[2]),
                parts.length > 3 ? promotion(parts[3]) : null);
    }

    private static LegalCommand legal(String[] parts) {
        if (parts.length < 2) throw new IllegalArgumentException("Uso: LEGAL <casilla>");
        return new LegalCommand(Square.from(parts[1]));
    }

    private static PieceType promotion(String value) {
        return switch (Character.toUpperCase(value.charAt(0))) {
            case 'Q' -> PieceType.QUEEN;
            case 'R' -> PieceType.ROOK;
            case 'B' -> PieceType.BISHOP;
            case 'N', 'K' -> PieceType.KNIGHT;
            default -> throw new IllegalArgumentException("Promoción inválida: " + value);
        };
    }
}
