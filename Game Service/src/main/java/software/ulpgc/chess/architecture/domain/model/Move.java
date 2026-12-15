package software.ulpgc.chess.architecture.domain.model;

/** A move from one square to another. {@code promotion} is the piece a pawn promotes to (null = queen). */
public record Move(Square from, Square to, PieceType promotion) {

    public Move {
        if (promotion == PieceType.KING || promotion == PieceType.PAWN)
            throw new IllegalArgumentException("Invalid promotion: " + promotion);
    }

    /** Reads a move in UCI notation: "e2e4", or "e7e8q" for a promotion. */
    public static Move fromUci(String uci) {
        if (uci == null || (uci.length() != 4 && uci.length() != 5))
            throw new IllegalArgumentException("Invalid move: " + uci);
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

    /** 1 if it advances towards rank 8, -1 if it goes towards rank 1 and 0 if the rank does not change. */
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

    /** A single square in any direction. */
    public boolean isSingleStep() {
        return Math.max(fileDifference(), rankDifference()) == 1;
    }

    public boolean isLShape() {
        return fileDifference() * rankDifference() == 2;
    }
}
