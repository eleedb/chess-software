package software.ulpgc.chess.architecture.domain.service.rules;

import software.ulpgc.chess.architecture.domain.model.*;

public class SelfCheckRule implements Rule {
    private final ChessRulesEngine rulesEngine;

    public SelfCheckRule(ChessRulesEngine rulesEngine) {
        this.rulesEngine = rulesEngine;
    }

    @Override
    public boolean checkRule(Board board, Move move, Color turn, State state) {
        Board nextBoard = board.move(move.squareFrom(), move.squareTo(), move.promotionPiece(), state.enPassantSquare());
        return !rulesEngine.isInCheck(nextBoard, move.playerColor(), state);
    }
}