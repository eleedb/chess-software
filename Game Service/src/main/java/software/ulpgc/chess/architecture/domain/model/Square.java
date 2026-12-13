package software.ulpgc.chess.architecture.domain.model;

import java.util.ArrayList;
import java.util.List;

/** Casilla del tablero. Columna (file) y fila (rank) van de 1 a 8: "a1" es (1, 1) y "h8" es (8, 8). */
public record Square(int file, int rank) {
    public static final List<Square> ALL = allSquares();

    public static Square from(String notation) {
        return new Square(notation.charAt(0) - 'a' + 1, notation.charAt(1) - '0');
    }

    public String notation() {
        return "" + (char) ('a' + file - 1) + rank;
    }

    /** La casilla vecina en dirección a {@code target}, en línea recta o en diagonal. */
    public Square towards(Square target) {
        return new Square(file + Integer.compare(target.file, file), rank + Integer.compare(target.rank, rank));
    }

    private static List<Square> allSquares() {
        List<Square> squares = new ArrayList<>();
        for (int rank = 1; rank <= 8; rank++)
            for (int file = 1; file <= 8; file++) squares.add(new Square(file, rank));
        return List.copyOf(squares);
    }
}
