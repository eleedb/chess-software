package software.ulpgc.chess.architecture.domain.service.rules;

import software.ulpgc.chess.architecture.domain.service.MoveValidator;
import software.ulpgc.chess.architecture.domain.service.Rule;
import software.ulpgc.chess.architecture.model.Board;
import software.ulpgc.chess.architecture.model.Color;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.State;

public class DrawRule implements Rule {
    private final MoveValidator rulesEngine;
    private final Board board;
    private final State state;
    private final Color turn;

    public DrawRule(MoveValidator rulesEngine) {
        this.rulesEngine = rulesEngine;
        this.board = rulesEngine.getBoard();
        this.state = rulesEngine.getState();
        this.turn = rulesEngine.getTurn();
    }
    @Override
    public boolean checkRule(Move move) {
        return rulesEngine.isStalemate(board, turn, state) || rulesEngine.isInsufficientMaterial(board) || isFiftyMoveRule(state);
    }

    private boolean isFiftyMoveRule(State state) {
        return state.halfMoveClock() >= 100;
    }


}
