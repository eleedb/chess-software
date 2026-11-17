package software.ulpgc.chess.architecture.domain.service.rules;

import software.ulpgc.chess.architecture.domain.model.*;

public interface Rule {
    boolean checkRule(Board board, Move move, Color turn, State state);
}
