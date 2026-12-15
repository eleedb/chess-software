package software.ulpgc.frontend.architecture.model;

import java.util.HashMap;
import java.util.Map;

/** Where each piece is, read from a FEN. Squares are named like "e4" and white pieces are in upper case. */
public class Position {
    private final Map<String, Character> pieces = new HashMap<>();

    public Position(String fen) {
        String[] rows = fen.split("/");
        for (int row = 0; row < 8; row++) readRow(rows[row], 8 - row);
    }

    private void readRow(String row, int rank) {
        char file = 'a';
        for (char symbol : row.toCharArray()) {
            if (Character.isDigit(symbol)) {
                file += symbol - '0'; // a number means empty squares
            } else {
                pieces.put("" + file + rank, symbol);
                file++;
            }
        }
    }

    /** Letter of the piece, or null if the square is empty. */
    public Character pieceAt(String square) {
        return pieces.get(square);
    }

    public boolean hasPieceOf(Side side, String square) {
        Character piece = pieceAt(square);
        return piece != null && sideOf(piece) == side;
    }

    public static Side sideOf(char piece) {
        return Character.isUpperCase(piece) ? Side.WHITE : Side.BLACK;
    }
}
