package software.ulpgc.chess.architecture.domain.model;

/** Jugada de una casilla a otra. {@code promotion} es la pieza a la que corona un peón (null = dama). */
public record Move(Square from, Square to, PieceType promotion) {

    public Move {
        if (promotion == PieceType.KING || promotion == PieceType.PAWN)
            throw new IllegalArgumentException("Promoción inválida: " + promotion);
    }

    /** Lee una jugada en notación UCI: "e2e4", o "e7e8q" si corona. */
    public static Move fromUci(String uci) {
        if (uci == null || (uci.length() != 4 && uci.length() != 5))
            throw new IllegalArgumentException("Movimiento inválido: " + uci);
        PieceType promotion = uci.length() == 5 ? PieceType.fromSymbol(uci.charAt(4)) : null;
        return new Move(Square.from(uci.substring(0, 2)), Square.from(uci.substring(2, 4)), promotion);
    }

    public String toUci() {
        return from.notation() + to.notation() + (promotion == null ? "" : promotion.symbol());
    }

    public int fileDifference() {
        return Math.abs(to.file().value() - from.file().value());
    }

    public int rankDifference() {
        return Math.abs(to.rank().value() - from.rank().value());
    }

    /** 1 si avanza hacia la fila 8, -1 si va hacia la 1 y 0 si no cambia de fila. */
    public int rankDirection() {
        return Integer.compare(to.rank().value(), from.rank().value());
    }

    public boolean isHorizontal() {
        return rankDifference() == 0 && fileDifference() > 0;
    }

    public boolean isVertical() {
        return fileDifference() == 0 && rankDifference() > 0;
    }

    public boolean isStraight() {
        return isHorizontal() || isVertical();
    }

    public boolean isDiagonal() {
        return fileDifference() == rankDifference() && fileDifference() > 0;
    }

    /** Una sola casilla en cualquier dirección. */
    public boolean isSingleStep() {
        return Math.max(fileDifference(), rankDifference()) == 1;
    }

    public boolean isLShape() {
        return fileDifference() * rankDifference() == 2;
    }
}
