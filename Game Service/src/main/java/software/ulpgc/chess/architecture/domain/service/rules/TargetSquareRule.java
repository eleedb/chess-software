package software.ulpgc.chess.architecture.domain.service.rules;

import software.ulpgc.chess.architecture.domain.model.*;

public class TargetSquareRule implements Rule {
    @Override
    public boolean checkRule(Board board, Move move, Color turn, State state) {
        Piece targetPiece = board.pieceAt(move.squareTo());
        return targetPiece == null || targetPiece.color() != move.playerColor();
    }
}
