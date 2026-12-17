package software.ulpgc.chess.architecture.domain.rules.piecemoves;

import software.ulpgc.chess.architecture.domain.model.Board;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.model.Piece;
import software.ulpgc.chess.architecture.domain.model.PieceType;
import software.ulpgc.chess.architecture.domain.model.Position;
import software.ulpgc.chess.architecture.domain.model.Square;
import software.ulpgc.chess.architecture.domain.rules.Rule;

/** En passant: the pawn moves diagonally to the square an enemy pawn has just jumped over. */
public class EnPassantRule implements Rule {
    private final Board board;
    private final Square enPassantSquare;

    public EnPassantRule(Position position) {
        this.board = position.board();
        this.enPassantSquare = position.state().enPassantSquare();
    }

    @Override
    public boolean isLegal(Move move) {
        Piece piece = board.pieceAt(move.from());
        return isMovingPawn(piece)
                && move.to().equals(enPassantSquare)
                && move.isDiagonal() && move.isSingleStep()
                && move.rankDirection() == piece.color().pawnDirection();
    }

    private static boolean isMovingPawn(Piece piece) {
        return piece.type() == PieceType.PAWN;
    }
}
