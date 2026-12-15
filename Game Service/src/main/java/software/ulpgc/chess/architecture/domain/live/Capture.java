package software.ulpgc.chess.architecture.domain.live;

import software.ulpgc.chess.architecture.domain.model.Piece;
import software.ulpgc.chess.architecture.domain.model.Square;

/** Captured piece and the square it was on (in en passant it is not the target square). */
public record Capture(Square square, Piece piece) {
}
