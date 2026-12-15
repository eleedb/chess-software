package software.ulpgc.chess.architecture.domain.rules.piecemoves;

import software.ulpgc.chess.architecture.domain.model.Board;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.model.Piece;
import software.ulpgc.chess.architecture.domain.model.PieceType;
import software.ulpgc.chess.architecture.domain.model.Position;
import software.ulpgc.chess.architecture.domain.model.Square;
import software.ulpgc.chess.architecture.domain.rules.Rule;

/** Captura al paso: el peón va en diagonal a la casilla que acaba de saltar un peón rival. */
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
        return piece.type() == PieceType.PAWN
                && move.to().equals(enPassantSquare)
                && move.isDiagonal() && move.isSingleStep()
                && move.rankDirection() == piece.color().pawnDirection();
    }
}
