package software.ulpgc.chess.infrastructure.adapters.FEN;

import software.ulpgc.chess.architecture.model.Board;
import software.ulpgc.chess.architecture.model.Color;
import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.model.State;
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

    public Game deserialize(String fen) {
        String[] parts = checkFen(fen);

        Board board = boardDeserializer.deserialize(parts[0]);

        Color currentTurn = parts[1].equalsIgnoreCase("w") ? Color.WHITE : Color.BLACK;

        State state = getState(parts);

        return new Game(board, state, currentTurn);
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