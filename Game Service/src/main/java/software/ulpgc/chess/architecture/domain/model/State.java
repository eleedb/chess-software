package software.ulpgc.chess.architecture.domain.model;

import static software.ulpgc.chess.architecture.domain.model.Color.BLACK;
import static software.ulpgc.chess.architecture.domain.model.Color.WHITE;

/** Lo que, además de las piezas, decide qué jugadas son legales: el turno, los enroques y la captura al paso. */
public record State(Color turn, boolean whiteKingside, boolean whiteQueenside,
                    boolean blackKingside, boolean blackQueenside, Square enPassant) {

    public static State initial() {
        return new State(WHITE, true, true, true, true, null);
    }

    public boolean canCastle(Color color, boolean kingside) {
        if (color == WHITE) return kingside ? whiteKingside : whiteQueenside;
        return kingside ? blackKingside : blackQueenside;
    }

    public State next(Move move, Piece moved) {
        boolean whiteKingMoved = moved.equals(new Piece(WHITE, PieceType.KING));
        boolean blackKingMoved = moved.equals(new Piece(BLACK, PieceType.KING));
        return new State(turn.opposite(),
                whiteKingside && !whiteKingMoved && !touches(move, "h1"),
                whiteQueenside && !whiteKingMoved && !touches(move, "a1"),
                blackKingside && !blackKingMoved && !touches(move, "h8"),
                blackQueenside && !blackKingMoved && !touches(move, "a8"),
                enPassantAfter(move, moved));
    }

    /** Si la torre sale de su esquina o la capturan allí, se pierde ese enroque. */
    private static boolean touches(Move move, String corner) {
        Square square = Square.from(corner);
        return move.from().equals(square) || move.to().equals(square);
    }

    /** Tras avanzar un peón dos casillas, el rival puede capturarlo al paso en la casilla que ha saltado. */
    private static Square enPassantAfter(Move move, Piece moved) {
        boolean doubleStep = moved.type() == PieceType.PAWN && Math.abs(move.to().rank() - move.from().rank()) == 2;
        return doubleStep ? new Square(move.from().file(), (move.from().rank() + move.to().rank()) / 2) : null;
    }
}
