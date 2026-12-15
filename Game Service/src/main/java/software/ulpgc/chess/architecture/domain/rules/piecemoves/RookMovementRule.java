package software.ulpgc.chess.architecture.domain.rules.piecemoves;

import software.ulpgc.chess.architecture.domain.model.Board;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.model.PieceType;
import software.ulpgc.chess.architecture.domain.model.Position;
import software.ulpgc.chess.architecture.domain.rules.Rule;

/** The rook moves in a straight line, without jumping over pieces. */
public class RookMovementRule implements Rule {
    private final Board board;

    public RookMovementRule(Position position) {
        this.board = position.board();
    }

    @Override
    public boolean isLegal(Move move) {
        return isMovingRook(move) && move.isStraight() && board.isPathClear(move.from(), move.to());
    }

    private boolean isMovingRook(Move move) {
        return board.pieceAt(move.from()).type() == PieceType.ROOK;
    }
}
