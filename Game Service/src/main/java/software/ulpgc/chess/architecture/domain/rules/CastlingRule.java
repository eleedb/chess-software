package software.ulpgc.chess.architecture.domain.rules;

import software.ulpgc.chess.architecture.domain.model.*;

/**
 * Enroque: el rey va dos casillas hacia una torre que no se ha movido, sin piezas entre medias,
 * sin estar en jaque y sin pasar ni caer en una casilla atacada.
 */
public class CastlingRule implements Rule {

    @Override
    public boolean allows(Move move, Board board, State state) {
        if (!board.isCastling(move)) return true;

        Color color = state.turn();
        int home = color == Color.WHITE ? 1 : 8;
        boolean kingside = move.to().file() > move.from().file();
        Square rook = new Square(kingside ? 8 : 1, home);
        Square passing = new Square(kingside ? 6 : 4, home);
        return move.from().equals(new Square(5, home)) && move.to().rank() == home
                && state.canCastle(color, kingside)
                && board.isPathClear(move.from(), rook)
                && !board.isInCheck(color)
                && !board.isAttacked(passing, color.opposite())
                && !board.isAttacked(move.to(), color.opposite());
    }
}
