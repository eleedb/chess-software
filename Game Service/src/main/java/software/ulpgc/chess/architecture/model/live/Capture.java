package software.ulpgc.chess.architecture.model.live;

import software.ulpgc.chess.architecture.model.Color;
import software.ulpgc.chess.architecture.model.PieceType;
import software.ulpgc.chess.architecture.model.Square;

/** Pieza capturada y casilla donde estaba (en captura al paso no coincide con el destino). */
public record Capture(Square square, PieceType piece, Color color) {
}
