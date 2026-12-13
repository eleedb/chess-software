package software.ulpgc.chess.architecture.domain.rules;

import software.ulpgc.chess.architecture.domain.model.Board;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.model.Piece;
import software.ulpgc.chess.architecture.domain.model.State;

/** Solo se pueden mover piezas propias. */
public class OwnershipRule implements Rule {

    @Override
    public boolean allows(Move move, Board board, State state) {
        Piece piece = board.pieceAt(move.from());
        return piece != null && piece.color() == state.turn();
    }
}
