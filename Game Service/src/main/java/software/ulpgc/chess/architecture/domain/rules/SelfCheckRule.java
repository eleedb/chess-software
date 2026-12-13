package software.ulpgc.chess.architecture.domain.rules;

import software.ulpgc.chess.architecture.domain.model.Board;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.model.State;

/** Ninguna jugada puede dejar al propio rey en jaque. */
public class SelfCheckRule implements Rule {

    @Override
    public boolean allows(Move move, Board board, State state) {
        return !board.move(move, state.enPassant()).isInCheck(state.turn());
    }
}
