package software.ulpgc.chess.architecture.domain.service.rules;

import software.ulpgc.chess.architecture.domain.service.MoveValidator;
import software.ulpgc.chess.architecture.domain.service.Rule;
import software.ulpgc.chess.architecture.model.Board;
import software.ulpgc.chess.architecture.model.Color;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.State;

public class SelfCheckRule implements Rule {
    private final MoveValidator rulesEngine;
    private final Board board;
    private final Color turn;
    private final State state;

    public SelfCheckRule(MoveValidator rulesEngine) {
        this.rulesEngine = rulesEngine;
        this.board = rulesEngine.getBoard();
        this.turn = rulesEngine.getTurn();
        this.state = rulesEngine.getState();
    }

    @Override
    public boolean checkRule(Move move) {
        Board nextBoard = board.move(move.squareFrom(), move.squareTo(), move.promotionPiece(), state.enPassantSquare());
        return !rulesEngine.isInCheck(nextBoard, move.playerColor(), state);
    }
}