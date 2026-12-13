package software.ulpgc.chess.architecture.domain.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static software.ulpgc.chess.architecture.domain.model.Color.BLACK;
import static software.ulpgc.chess.architecture.domain.model.Color.WHITE;
import static software.ulpgc.chess.architecture.domain.model.PieceType.*;

/** Posición de las piezas. Es inmutable: mover devuelve un tablero nuevo. */
public record Board(Map<Square, Piece> pieces) {
    private static final PieceType[] BACK_RANK = {ROOK, KNIGHT, BISHOP, QUEEN, KING, BISHOP, KNIGHT, ROOK};

    public Board {
        pieces = Map.copyOf(pieces);
    }

    public static Board initial() {
        Map<Square, Piece> pieces = new HashMap<>();
        for (int file = 1; file <= 8; file++) {
            pieces.put(new Square(file, 1), new Piece(WHITE, BACK_RANK[file - 1]));
            pieces.put(new Square(file, 2), new Piece(WHITE, PAWN));
            pieces.put(new Square(file, 7), new Piece(BLACK, PAWN));
            pieces.put(new Square(file, 8), new Piece(BLACK, BACK_RANK[file - 1]));
        }
        return new Board(pieces);
    }

    public Piece pieceAt(Square square) {
        return pieces.get(square);
    }

    /** El rey se mueve dos columnas: es un enroque. */
    public boolean isCastling(Move move) {
        return pieceAt(move.from()).type() == KING && Math.abs(move.to().file() - move.from().file()) == 2;
    }

    /** Aplica la jugada, incluidos los casos especiales: captura al paso, torre del enroque y coronación. */
    public Board move(Move move, Square enPassant) {
        Map<Square, Piece> next = new HashMap<>(pieces);
        Piece piece = next.remove(move.from());
        if (piece.type() == PAWN && move.to().equals(enPassant))
            next.remove(new Square(move.to().file(), move.from().rank()));
        if (isCastling(move)) {
            boolean kingside = move.to().file() > move.from().file();
            int rank = move.from().rank();
            next.put(new Square(kingside ? 6 : 4, rank), next.remove(new Square(kingside ? 8 : 1, rank)));
        }
        next.put(move.to(), isPromotion(piece, move.to()) ? promoted(piece.color(), move.promotion()) : piece);
        return new Board(next);
    }

    public boolean isPathClear(Square from, Square to) {
        for (Square square = from.towards(to); !square.equals(to); square = square.towards(to))
            if (pieces.containsKey(square)) return false;
        return true;
    }

    /** Si la pieza de {@code from} amenaza la casilla {@code to} según su forma de moverse (sin mirar jaques). */
    public boolean attacks(Square from, Square to) {
        Piece piece = pieceAt(from);
        int files = Math.abs(to.file() - from.file()), ranks = Math.abs(to.rank() - from.rank());
        if (files == 0 && ranks == 0) return false;
        boolean straight = files == 0 || ranks == 0, diagonal = files == ranks;
        return switch (piece.type()) {
            case PAWN -> files == 1 && to.rank() - from.rank() == piece.color().pawnDirection();
            case KNIGHT -> files * ranks == 2;
            case KING -> files <= 1 && ranks <= 1;
            case ROOK -> straight && isPathClear(from, to);
            case BISHOP -> diagonal && isPathClear(from, to);
            case QUEEN -> (straight || diagonal) && isPathClear(from, to);
        };
    }

    public boolean isAttacked(Square square, Color attacker) {
        return pieces.entrySet().stream()
                .anyMatch(entry -> entry.getValue().color() == attacker && attacks(entry.getKey(), square));
    }

    public boolean isInCheck(Color color) {
        Square king = pieces.entrySet().stream()
                .filter(entry -> entry.getValue().equals(new Piece(color, KING)))
                .map(Map.Entry::getKey)
                .findFirst().orElseThrow();
        return isAttacked(king, color.opposite());
    }

    /** Nadie puede dar mate: solo quedan los reyes y un caballo, o alfiles que van todos por el mismo color. */
    public boolean hasInsufficientMaterial() {
        List<Square> minorPieces = new ArrayList<>();
        for (Map.Entry<Square, Piece> entry : pieces.entrySet()) {
            PieceType type = entry.getValue().type();
            if (type == KING) continue;
            if (type != BISHOP && type != KNIGHT) return false;
            minorPieces.add(entry.getKey());
        }
        if (minorPieces.size() <= 1) return true;
        int shade = shadeOf(minorPieces.get(0));
        return minorPieces.stream().allMatch(square -> pieceAt(square).type() == BISHOP && shadeOf(square) == shade);
    }

    private static boolean isPromotion(Piece piece, Square to) {
        return piece.type() == PAWN && (to.rank() == 1 || to.rank() == 8);
    }

    private static Piece promoted(Color color, PieceType promotion) {
        return new Piece(color, promotion == null ? QUEEN : promotion);
    }

    private static int shadeOf(Square square) {
        return (square.file() + square.rank()) % 2;
    }
}
