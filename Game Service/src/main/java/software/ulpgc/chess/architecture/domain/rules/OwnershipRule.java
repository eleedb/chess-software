package software.ulpgc.chess.architecture.domain.rules;

import software.ulpgc.chess.architecture.domain.model.Board;
import software.ulpgc.chess.architecture.domain.model.Color;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.model.Piece;
import software.ulpgc.chess.architecture.domain.model.Position;

/** Only one's own pieces can be moved. */
public class OwnershipRule implements Rule {
    private final Board board;
    private final Color turn;

    public OwnershipRule(Position position) {
        this.board = position.board();
        this.turn = position.turn();
    }

    @Override
    public boolean isLegal(Move move) {
        Piece piece = board.pieceAt(move.from());
        return piece != null && piece.color() == turn;
    }
}
