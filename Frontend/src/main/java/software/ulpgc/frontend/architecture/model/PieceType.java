package software.ulpgc.frontend.architecture.model;

/** Piece types, from most to least valuable: also the order in which captures are shown. */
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

    /** @param letter the FEN letter, upper case (White) or lower case (Black) */
    public static PieceType of(char letter) {
        for (PieceType type : values())
            if (type.letter == Character.toUpperCase(letter)) return type;
        throw new IllegalArgumentException("Unknown piece: " + letter);
    }
}
