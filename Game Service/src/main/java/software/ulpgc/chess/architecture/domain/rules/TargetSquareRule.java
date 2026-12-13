package software.ulpgc.chess.architecture.domain.rules;

import software.ulpgc.chess.architecture.domain.model.Board;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.model.Piece;
import software.ulpgc.chess.architecture.domain.model.State;

/** No se puede mover a una casilla ocupada por una pieza propia. */
public class TargetSquareRule implements Rule {

    @Override
    public boolean allows(Move move, Board board, State state) {
        Piece target = board.pieceAt(move.to());
        return target == null || target.color() != state.turn();
    }
}
