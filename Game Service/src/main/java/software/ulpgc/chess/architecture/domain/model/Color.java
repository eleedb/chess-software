package software.ulpgc.chess.architecture.domain.model;

public enum Color {
    WHITE, BLACK;

    public Color opposite() {
        return this == WHITE ? BLACK : WHITE;
    }

    /** Sentido en el que avanzan sus peones: las blancas hacia la fila 8 y las negras hacia la 1. */
    public int pawnDirection() {
        return this == WHITE ? 1 : -1;
    }
}
