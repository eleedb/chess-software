package software.ulpgc.chess.architecture.domain.model;

public record Piece(Color color, PieceType type) {

    /** Letra de la pieza en notación FEN: mayúscula para las blancas y minúscula para las negras. */
    public char symbol() {
        return color == Color.WHITE ? Character.toUpperCase(type.symbol()) : type.symbol();
    }
}
