package software.ulpgc.chess.architecture.domain.rules;

import software.ulpgc.chess.architecture.domain.model.Board;
import software.ulpgc.chess.architecture.domain.model.Color;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.model.Position;
import software.ulpgc.chess.architecture.domain.model.State;

/** Ninguna jugada puede dejar al propio rey en jaque. */
public class SelfCheckRule implements Rule {
    private final Board board;
    private final State state;
    private final Color turn;

    public SelfCheckRule(Position position) {
        this.board = position.board();
        this.state = position.state();
        this.turn = position.turn();
    }

    @Override
    public boolean isLegal(Move move) {
        return !PieceMovementRule.isInCheck(board.move(move, state.enPassantSquare()), turn);
    }
}
