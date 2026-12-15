package software.ulpgc.chess.architecture.domain.model;

public enum Color {
    WHITE, BLACK;

    public Color opposite() {
        return this == WHITE ? BLACK : WHITE;
    }

    /** Direction in which its pawns advance: White towards rank 8 and Black towards rank 1. */
    public int pawnDirection() {
        return this == WHITE ? 1 : -1;
    }
}
