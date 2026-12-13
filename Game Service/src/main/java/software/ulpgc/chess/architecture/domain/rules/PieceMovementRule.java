package software.ulpgc.chess.architecture.domain.rules;

import software.ulpgc.chess.architecture.domain.model.*;

/** Cada pieza se mueve según su tipo. Los peones avanzan recto y capturan en diagonal (también al paso). */
public class PieceMovementRule implements Rule {

    @Override
    public boolean allows(Move move, Board board, State state) {
        if (board.isCastling(move)) return true; // lo comprueba CastlingRule
        Piece piece = board.pieceAt(move.from());
        if (piece.type() != PieceType.PAWN) return board.attacks(move.from(), move.to());
        return isPawnMove(move, board, state, piece.color());
    }

    private static boolean isPawnMove(Move move, Board board, State state, Color color) {
        int files = Math.abs(move.to().file() - move.from().file());
        int forward = (move.to().rank() - move.from().rank()) * color.pawnDirection();
        boolean targetEmpty = board.pieceAt(move.to()) == null;
        boolean onStartingRank = move.from().rank() == (color == Color.WHITE ? 2 : 7);

        if (files == 0 && forward == 1) return targetEmpty;
        if (files == 0 && forward == 2) return onStartingRank && targetEmpty && board.isPathClear(move.from(), move.to());
        if (files == 1 && forward == 1) return !targetEmpty || move.to().equals(state.enPassant());
        return false;
    }
}
