package software.ulpgc.chess.architecture.domain.rules.piecemoves;

import software.ulpgc.chess.architecture.domain.model.*;
import software.ulpgc.chess.architecture.domain.rules.PieceMovementRule;
import software.ulpgc.chess.architecture.domain.rules.Rule;

/**
 * Castling: the king moves two squares towards a rook that has not moved, with no pieces in between,
 * without being in check and without crossing or landing on an attacked square.
 */
public class CastlingRule implements Rule {
    private final Board board;
    private final State state;
    private final Color turn;

    public CastlingRule(Position position) {
        this.board = position.board();
        this.state = position.state();
        this.turn = position.turn();
    }

    @Override
    public boolean isLegal(Move move) {
        if (!board.isCastling(move)) return false;

        Rank home = turn == Color.WHITE ? Rank.R1 : Rank.R8;
        boolean kingside = move.to().file() == File.G;
        Square rook = new Square(kingside ? File.H : File.A, home);
        Square passing = new Square(kingside ? File.F : File.D, home);

        return move.from().equals(new Square(File.E, home)) && move.to().rank() == home
                && hasCastlingRight(kingside)
                && board.pieceAt(rook) == Piece.of(turn, PieceType.ROOK)
                && board.isPathClear(move.from(), rook)
                && !PieceMovementRule.isInCheck(board, turn)
                && !isPathAttacked(board, passing, move.to(), turn.opposite());
    }

    private boolean isPathAttacked(Board board, Square passing, Square to, Color opposite) {
        return PieceMovementRule.isAttacked(board, passing, opposite) || PieceMovementRule.isAttacked(board, to, opposite);
    }

    private boolean hasCastlingRight(boolean kingside) {
        if (turn == Color.WHITE) return kingside ? state.whiteCanCastleKingSide() : state.whiteCanCastleQueenSide();
        return kingside ? state.blackCanCastleKingSide() : state.blackCanCastleQueenSide();
    }
}
