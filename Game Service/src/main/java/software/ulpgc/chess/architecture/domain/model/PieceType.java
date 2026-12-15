package software.ulpgc.chess.architecture.domain.model;

import java.util.Arrays;

public enum PieceType {
    PAWN('p'), ROOK('r'), KNIGHT('n'), BISHOP('b'), QUEEN('q'), KING('k');

    private final char symbol;

    PieceType(char symbol) {
        this.symbol = symbol;
    }

    public char symbol() {
        return symbol;
    }

    public static PieceType fromSymbol(char symbol) {
        return Arrays.stream(values())
                .filter(type -> type.symbol == Character.toLowerCase(symbol))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Pieza inválida: " + symbol));
    }
}
