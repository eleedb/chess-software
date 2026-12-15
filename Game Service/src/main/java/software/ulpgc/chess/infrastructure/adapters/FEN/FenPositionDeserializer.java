package software.ulpgc.chess.infrastructure.adapters.FEN;

import software.ulpgc.chess.architecture.domain.model.Board;
import software.ulpgc.chess.architecture.domain.model.Color;
import software.ulpgc.chess.architecture.domain.model.Piece;
import software.ulpgc.chess.architecture.domain.model.Position;
import software.ulpgc.chess.architecture.domain.model.State;
import software.ulpgc.chess.architecture.ports.BoardDeserializer;
import software.ulpgc.chess.architecture.ports.PositionDeserializer;
import software.ulpgc.chess.architecture.ports.StateDeserializer;

public class FenPositionDeserializer implements PositionDeserializer {

    private final BoardDeserializer boardDeserializer;
    private final StateDeserializer stateDeserializer;

    public FenPositionDeserializer(BoardDeserializer boardDeserializer, StateDeserializer stateDeserializer) {
        this.boardDeserializer = boardDeserializer;
        this.stateDeserializer = stateDeserializer;
    }

    @Override
    public Position deserialize(String fen) {
        String[] parts = checkFen(fen);

        Board board = boardDeserializer.deserialize(parts[0]);

        checkKings(board);
        Color currentTurn = turnOf(parts[1]);

        State state = getState(parts);

        return new Position(board, state, currentTurn);
    }

    private static void checkKings(Board board) {
        for (Piece king : new Piece[]{Piece.WhiteKing, Piece.BlackKing})
            if (board.pieces().values().stream().filter(piece -> piece == king).count() != 1)
                throw new IllegalArgumentException("Un FEN válido debe tener un rey de cada color.");
    }

    private static Color turnOf(String part) {
        return switch (part) {
            case "w" -> Color.WHITE;
            case "b" -> Color.BLACK;
            default -> throw new IllegalArgumentException("Turno FEN inválido: " + part);
        };
    }

    private static String[] checkFen(String fen) {
        if (fen == null || fen.isBlank()) {
            throw new IllegalArgumentException("La cadena FEN no puede estar vacía.");
        }

        String[] parts = fen.trim().split("\\s+");
        if (parts.length != 6) {
            throw new IllegalArgumentException("Un FEN válido debe contener exactamente 6 campos. Recibidos: " + parts.length);
        }
        return parts;
    }

    private State getState(String[] parts) {
        String statePart = parts[2] + " " + parts[3] + " " + parts[4] + " " + parts[5];
        return stateDeserializer.deserialize(statePart);
    }
}