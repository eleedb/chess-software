package software.ulpgc.chess.architecture.domain.service;

import software.ulpgc.chess.architecture.model.*;
import software.ulpgc.chess.architecture.model.live.Capture;

import java.util.Optional;

/** Averigua, ANTES de ejecutar un movimiento, qué pieza captura (incluida la captura al paso). */
public class CaptureDetector {

    public Optional<Capture> detect(Board board, Move move) {
        Square from = move.squareFrom(), to = move.squareTo();
        Piece moving = board.pieceAt(from);
        Piece target = board.pieceAt(to);

        boolean enPassant = moving != null && moving.type() == PieceType.PAWN
                && target == null && from.file() != to.file();
        if (enPassant) {
            Piece victim = move.playerColor() == Color.WHITE ? Piece.BlackPawn : Piece.WhitePawn;
            return Optional.of(new Capture(new Square(to.file(), from.rank()), victim.type(), victim.color()));
        }
        return target == null ? Optional.empty() : Optional.of(new Capture(to, target.type(), target.color()));
    }
}
