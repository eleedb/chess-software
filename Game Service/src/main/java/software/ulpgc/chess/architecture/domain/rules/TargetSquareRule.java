package software.ulpgc.chess.architecture.domain.rules;

import software.ulpgc.chess.architecture.domain.model.Board;
import software.ulpgc.chess.architecture.domain.model.Color;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.model.Piece;
import software.ulpgc.chess.architecture.domain.model.Position;

/** No se puede mover a una casilla ocupada por una pieza propia. */
public class TargetSquareRule implements Rule {
    private final Board board;
    private final Color turn;

    public TargetSquareRule(Position position) {
        this.board = position.board();
        this.turn = position.turn();
    }

    @Override
    public boolean isLegal(Move move) {
        Piece target = board.pieceAt(move.to());
        return target == null || target.color() != turn;
    }
}
