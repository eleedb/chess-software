package software.ulpgc.chess.architecture.model;

public record Move (Square squareFrom, Square squareTo, Color playerColor, PieceType promotionPiece){
    public Move(Square squareFrom, Square squareTo, Color playerColor) {
        this(squareFrom, squareTo, playerColor, null);
    }
    public static Move fromUci(String uci, Color color) {
        if (uci == null || (uci.length() != 4 && uci.length() != 5))
            throw new IllegalArgumentException("Movimiento inválido: " + uci);
        PieceType promotion = uci.length() == 5 ? promotionFrom(uci.charAt(4)) : null;
        return new Move(Square.from(uci.substring(0, 2)), Square.from(uci.substring(2, 4)), color, promotion);
    }

    private static PieceType promotionFrom(char c) {
        return switch (Character.toLowerCase(c)) {
            case 'q' -> PieceType.QUEEN;
            case 'r' -> PieceType.ROOK;
            case 'b' -> PieceType.BISHOP;
            case 'n' -> PieceType.KNIGHT;
            default -> throw new IllegalArgumentException("Promoción inválida: " + c);
        };
    }
}
