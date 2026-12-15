package software.ulpgc.chess.architecture.domain.rules.piecemoves;

import software.ulpgc.chess.architecture.domain.model.Board;
import software.ulpgc.chess.architecture.domain.model.Color;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.model.Piece;
import software.ulpgc.chess.architecture.domain.model.PieceType;
import software.ulpgc.chess.architecture.domain.model.Position;
import software.ulpgc.chess.architecture.domain.model.Rank;
import software.ulpgc.chess.architecture.domain.rules.Rule;

/** The pawn advances straight (one square, or two from its initial rank) and captures diagonally. En passant: {@link EnPassantRule}. */
public class PawnMovementRule implements Rule {
    private final Board board;

    public PawnMovementRule(Position position) {
        this.board = position.board();
    }

    @Override
    public boolean isLegal(Move move) {
        return isMovingPawn(move) && isForward(move)
                && (isSingleAdvance(move) || isDoubleAdvance(move) || isCapture(move));
    }

    private boolean isSingleAdvance(Move move) {
        return move.isVertical() && move.isSingleStep() && isEmpty(move);
    }

    private boolean isDoubleAdvance(Move move) {
        return move.isVertical() && move.rankDifference() == 2 && isAtStartingRank(move)
                && isEmpty(move) && board.isPathClear(move.from(), move.to());
    }

    private boolean isCapture(Move move) {
        return move.isDiagonal() && move.isSingleStep() && hasEnemyAtDestination(move);
    }

    private boolean isForward(Move move) {
        return move.rankDirection() == colorOf(move).pawnDirection();
    }

    private boolean isAtStartingRank(Move move) {
        return move.from().rank() == (colorOf(move) == Color.WHITE ? Rank.R2 : Rank.R7);
    }

    private boolean isEmpty(Move move) {
        return board.pieceAt(move.to()) == null;
    }

    private boolean hasEnemyAtDestination(Move move) {
        Piece target = board.pieceAt(move.to());
        return target != null && target.color() != colorOf(move);
    }

    private boolean isMovingPawn(Move move) {
        return board.pieceAt(move.from()).type() == PieceType.PAWN;
    }

    private Color colorOf(Move move) {
        return board.pieceAt(move.from()).color();
    }
}
