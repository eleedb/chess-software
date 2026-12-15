package software.ulpgc.frontend.architecture.model;

import java.util.HashMap;
import java.util.Map;

/** Dónde está cada pieza, a partir de un FEN. Las casillas se nombran "e4" y las piezas blancas van en mayúscula. */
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
                file += symbol - '0'; // un número son casillas vacías
            } else {
                pieces.put("" + file + rank, symbol);
                file++;
            }
        }
    }

    /** Letra de la pieza, o null si la casilla está vacía. */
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
