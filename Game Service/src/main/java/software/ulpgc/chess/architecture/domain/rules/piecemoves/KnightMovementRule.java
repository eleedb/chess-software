package software.ulpgc.chess.architecture.domain.rules.piecemoves;

import software.ulpgc.chess.architecture.domain.model.Board;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.model.PieceType;
import software.ulpgc.chess.architecture.domain.model.Position;
import software.ulpgc.chess.architecture.domain.rules.Rule;

/** The knight moves in an L shape and can jump over other pieces. */
public class KnightMovementRule implements Rule {
    private final Board board;

    public KnightMovementRule(Position position) {
        this.board = position.board();
    }

    @Override
    public boolean isLegal(Move move) {
        return isMovingKnight(move) && move.isLShape();
    }

    private boolean isMovingKnight(Move move) {
        return board.pieceAt(move.from()).type() == PieceType.KNIGHT;
    }
}
