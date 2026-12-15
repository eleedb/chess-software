package software.ulpgc.chess.infrastructure.adapters.FEN;

import software.ulpgc.chess.architecture.domain.model.Square;
import software.ulpgc.chess.architecture.domain.model.State;
import software.ulpgc.chess.architecture.ports.StateDeserializer;

public class FenStateDeserializer implements StateDeserializer {

    @Override
    public State deserialize(String fenStatePart) {
        // Formato esperado de la sección FEN: "KQkq e3 0 1" o similar
        String[] parts = fenStatePart.trim().split("\\s+");

        if (parts.length < 4) {
            throw new IllegalArgumentException("Cadena FEN de estado inválida: " + fenStatePart);
        }

        String castlingPart = parts[0];
        String enPassantPart = parts[1];
        int halfMoveClock = Integer.parseInt(parts[2]);
        int fullMoveNumber = Integer.parseInt(parts[3]);

        boolean wK = castlingPart.contains("K");
        boolean wQ = castlingPart.contains("Q");
        boolean bK = castlingPart.contains("k");
        boolean bQ = castlingPart.contains("q");

        Square enPassantSquare = getEnPassantSquare(enPassantPart);

        return new State(wK, wQ, bK, bQ, enPassantSquare, halfMoveClock, fullMoveNumber);
    }

    private static Square getEnPassantSquare(String enPassantPart) {
        Square enPassantSquare = null;
        if (!enPassantPart.equals("-")) {
            enPassantSquare = Square.from(enPassantPart);
        }
        return enPassantSquare;
    }
}