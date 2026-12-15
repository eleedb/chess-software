package software.ulpgc.chess.architecture.domain.rules.piecemoves;

import software.ulpgc.chess.architecture.domain.model.Board;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.model.PieceType;
import software.ulpgc.chess.architecture.domain.model.Position;
import software.ulpgc.chess.architecture.domain.rules.Rule;

/** The king moves one square in any direction. Castling is in {@link CastlingRule}. */
public class KingMovementRule implements Rule {
    private final Board board;

    public KingMovementRule(Position position) {
        this.board = position.board();
    }

    @Override
    public boolean isLegal(Move move) {
        return isMovingKing(move) && move.isSingleStep();
    }

    private boolean isMovingKing(Move move) {
        return board.pieceAt(move.from()).type() == PieceType.KING;
    }
}
