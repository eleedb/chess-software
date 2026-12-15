package software.ulpgc.frontend.architecture.model;

/** Tipos de pieza, de más a menos valiosa: es también el orden en que se enseñan las capturas. */
public enum PieceType {
    KING('K', 0), QUEEN('Q', 9), ROOK('R', 5), BISHOP('B', 3), KNIGHT('N', 3), PAWN('P', 1);

    private final char letter;
    private final int value;

    PieceType(char letter, int value) {
        this.letter = letter;
        this.value = value;
    }

    public int value() {
        return value;
    }

    /** @param letter la letra del FEN, en mayúscula (blancas) o minúscula (negras) */
    public static PieceType of(char letter) {
        for (PieceType type : values())
            if (type.letter == Character.toUpperCase(letter)) return type;
        throw new IllegalArgumentException("Pieza desconocida: " + letter);
    }
}
