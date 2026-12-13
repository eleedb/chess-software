package software.ulpgc.chess.architecture.domain.model;

/** Jugada de una casilla a otra. {@code promotion} es la pieza a la que corona un peón (null = dama). */
public record Move(Square from, Square to, PieceType promotion) {

    /** Lee una jugada en notación UCI: "e2e4", o "e7e8q" si corona. */
    public static Move fromUci(String uci) {
        PieceType promotion = uci.length() == 5 ? PieceType.fromSymbol(uci.charAt(4)) : null;
        return new Move(Square.from(uci.substring(0, 2)), Square.from(uci.substring(2, 4)), promotion);
    }

    public String toUci() {
        return from.notation() + to.notation() + (promotion == null ? "" : promotion.symbol());
    }
}
