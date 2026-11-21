package software.ulpgc.chess.architecture.domain.service.rules;

import software.ulpgc.chess.architecture.domain.service.MoveValidator;
import software.ulpgc.chess.architecture.domain.service.Rule;
import software.ulpgc.chess.architecture.model.*;

public class OwnershipRule implements Rule {
    private final MoveValidator rulesEngine;
    private final Board board;
    private final Color turn;

    public OwnershipRule(MoveValidator rulesEngine) {
        this.rulesEngine = rulesEngine;
        this.board = rulesEngine.getBoard();
        this.turn = rulesEngine.getTurn();
    }

    @Override
    public boolean checkRule( Move move) {
        Piece sourcePiece = board.pieceAt(move.squareFrom());
        return sourcePiece!=null && move.playerColor().equals(turn) && move.playerColor().equals(sourcePiece.color());
    }
}
