package software.ulpgc.chess.architecture.domain.service.rules;

import software.ulpgc.chess.architecture.domain.model.Board;
import software.ulpgc.chess.architecture.domain.model.Color;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.model.State;

public class DrawRule implements Rule {
    private final ChessRulesEngine rulesEngine;

    public DrawRule(ChessRulesEngine rulesEngine) {
        this.rulesEngine = rulesEngine;
    }
    @Override
    public boolean checkRule(Board board, Move move, Color turn, State state) {
        return rulesEngine.isStalemate(board, turn, state) || rulesEngine.isInsufficientMaterial(board) || isFiftyMoveRule(state);
    }

    private boolean isFiftyMoveRule(State state) {
        return state.halfMoveClock() >= 100;
    }


}
