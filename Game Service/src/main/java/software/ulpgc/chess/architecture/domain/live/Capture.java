package software.ulpgc.chess.architecture.domain.live;

import software.ulpgc.chess.architecture.domain.model.Piece;
import software.ulpgc.chess.architecture.domain.model.Square;

/** Pieza capturada y casilla donde estaba (en la captura al paso no es la casilla de destino). */
public record Capture(Square square, Piece piece) {
}
