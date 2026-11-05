package software.ulpgc.chess.architecture.domain.service.rules;

import software.ulpgc.chess.architecture.domain.model.*;

public class OwnershipRule implements Rule {
    @Override
    public boolean checkRule(Board board, Move move, Color turn, State state) {
        Piece sourcePiece = board.pieceAt(move.squareFrom());
        return sourcePiece!=null && move.playerColor().equals(turn) && move.playerColor().equals(sourcePiece.color());
    }
}
