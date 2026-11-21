package software.ulpgc.chess.architecture.domain.service.rules;

import software.ulpgc.chess.architecture.domain.service.MoveValidator;
import software.ulpgc.chess.architecture.domain.service.Rule;
import software.ulpgc.chess.architecture.model.*;

public class TargetSquareRule implements Rule {
    private final MoveValidator rulesEngine;
    private final Board board;

    public TargetSquareRule(MoveValidator rulesEngine) {
        this.rulesEngine = rulesEngine;
        this.board = rulesEngine.getBoard();
    }

    @Override
    public boolean checkRule(Move move) {
        Piece targetPiece = board.pieceAt(move.squareTo());
        return targetPiece == null || targetPiece.color() != move.playerColor();
    }
}
