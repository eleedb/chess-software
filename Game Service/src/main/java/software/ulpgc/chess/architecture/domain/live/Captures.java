package software.ulpgc.chess.architecture.domain.live;

import software.ulpgc.chess.architecture.domain.model.Board;
import software.ulpgc.chess.architecture.domain.model.Color;
import software.ulpgc.chess.architecture.domain.model.PieceType;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The pieces each color has captured, and the capture made by the last move, if any. */
class Captures {
    private final Map<Color, List<PieceType>> captured = new EnumMap<>(Color.class);
    private Capture last;

    Captures() {
        for (Color color : Color.values()) captured.put(color, new ArrayList<>());
    }

    /** Compares the board before and after a move, and records the piece it captured, if any. */
    void record(Color mover, Board before, Board after) {
        last = capturedPiece(before, after, mover.opposite()).orElse(null);
        if (last != null) captured.get(mover).add(last.piece().type());
    }

    /** The capture animation only makes sense live, not when a stored game is reopened. */
    void forgetLast() {
        last = null;
    }

    List<PieceType> by(Color color) {
        return List.copyOf(captured.get(color));
    }

    Optional<Capture> last() {
        return Optional.ofNullable(last);
    }

    /** The enemy piece that was there before the move and no longer is (this also detects en passant captures). */
    private static Optional<Capture> capturedPiece(Board before, Board after, Color victim) {
        return before.pieces().entrySet().stream()
                .filter(entry -> entry.getValue().color() == victim && !entry.getValue().equals(after.pieceAt(entry.getKey())))
                .map(entry -> new Capture(entry.getKey(), entry.getValue()))
                .findFirst();
    }
}
