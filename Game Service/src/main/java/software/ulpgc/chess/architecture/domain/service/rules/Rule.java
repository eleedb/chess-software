package software.ulpgc.chess.architecture.domain.service.rules;

import software.ulpgc.chess.architecture.model.Board;
import software.ulpgc.chess.architecture.model.Color;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.State;

public interface Rule {
    boolean checkRule(Board board, Move move, Color turn, State state);
}
