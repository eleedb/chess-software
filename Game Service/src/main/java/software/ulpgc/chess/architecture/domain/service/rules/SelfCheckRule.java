package software.ulpgc.chess.architecture.domain.service.rules;

import software.ulpgc.chess.architecture.model.Board;
import software.ulpgc.chess.architecture.model.Color;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.State;

public class SelfCheckRule implements Rule {
    private final MoveValidator rulesEngine;

    public SelfCheckRule(MoveValidator rulesEngine) {
        this.rulesEngine = rulesEngine;
    }

    @Override
    public boolean checkRule(Board board, Move move, Color turn, State state) {
        Board nextBoard = board.move(move.squareFrom(), move.squareTo(), move.promotionPiece(), state.enPassantSquare());
        return !rulesEngine.isInCheck(nextBoard, move.playerColor(), state);
    }
}