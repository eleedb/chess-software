package software.ulpgc.chess.architecture.domain.rules.piecemoves;

import software.ulpgc.chess.architecture.domain.model.Board;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.model.PieceType;
import software.ulpgc.chess.architecture.domain.model.Position;
import software.ulpgc.chess.architecture.domain.rules.Rule;

/** The bishop moves diagonally, without jumping over pieces. */
public class BishopMovementRule implements Rule {
    private final Board board;

    public BishopMovementRule(Position position) {
        this.board = position.board();
    }

    @Override
    public boolean isLegal(Move move) {
        return isMovingBishop(move) && move.isDiagonal() && board.isPathClear(move.from(), move.to());
    }

    private boolean isMovingBishop(Move move) {
        return board.pieceAt(move.from()).type() == PieceType.BISHOP;
    }
}
