package software.ulpgc.chess.architecture.domain.rules.piecemoves;

import software.ulpgc.chess.architecture.domain.model.Board;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.model.PieceType;
import software.ulpgc.chess.architecture.domain.model.Position;
import software.ulpgc.chess.architecture.domain.rules.Rule;

/** The queen moves in a straight line or diagonally, without jumping over pieces. */
public class QueenMovementRule implements Rule {
    private final Board board;

    public QueenMovementRule(Position position) {
        this.board = position.board();
    }

    @Override
    public boolean isLegal(Move move) {
        return isMovingQueen(move) && (move.isStraight() || move.isDiagonal()) && board.isPathClear(move.from(), move.to());
    }

    private boolean isMovingQueen(Move move) {
        return board.pieceAt(move.from()).type() == PieceType.QUEEN;
    }
}
