package software.ulpgc.chess.architecture.domain.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static software.ulpgc.chess.architecture.domain.model.Color.BLACK;
import static software.ulpgc.chess.architecture.domain.model.Color.WHITE;
import static software.ulpgc.chess.architecture.domain.model.PieceType.*;

/** Placement of the pieces. It is immutable: moving returns a new board. */
public record Board(Map<Square, Piece> pieces) {
    private static final PieceType[] BACK_RANK = {ROOK, KNIGHT, BISHOP, QUEEN, KING, BISHOP, KNIGHT, ROOK};

    public Board {
        pieces = Map.copyOf(pieces);
    }

    public static Board initial() {
        Map<Square, Piece> pieces = new HashMap<>();
        for (File file : File.values()) {
            pieces.put(new Square(file, Rank.R1), Piece.of(WHITE, BACK_RANK[file.ordinal()]));
            pieces.put(new Square(file, Rank.R2), Piece.WhitePawn);
            pieces.put(new Square(file, Rank.R7), Piece.BlackPawn);
            pieces.put(new Square(file, Rank.R8), Piece.of(BLACK, BACK_RANK[file.ordinal()]));
        }
        return new Board(pieces);
    }

    public Piece pieceAt(Square square) {
        return pieces.get(square);
    }

    /** The king moves two files: it is castling. */
    public boolean isCastling(Move move) {
        return pieceAt(move.from()).type() == KING && move.fileDifference() == 2;
    }

    /** Applies the move, including the special cases: en passant, the castling rook and promotion. */
    public Board move(Move move, Square enPassant) {
        Map<Square, Piece> next = new HashMap<>(pieces);
        Piece piece = next.remove(move.from());
        removeEnPassantCapture(move, enPassant, piece, next);
        if (isCastling(move)) {
            moveCastling(move, next);
        }
        next.put(move.to(), isPromotion(piece, move.to()) ? promoted(piece.color(), move.promotion()) : piece);
        return new Board(next);
    }

    private static void moveCastling(Move move, Map<Square, Piece> next) {
        boolean kingside = move.to().file() == File.G;
        Rank rank = move.from().rank();
        next.put(new Square(kingside ? File.F : File.D, rank), next.remove(new Square(kingside ? File.H : File.A, rank)));
    }

    private static void removeEnPassantCapture(Move move, Square enPassant, Piece piece, Map<Square, Piece> next) {
        if (piece.type() == PAWN && move.to().equals(enPassant))
            next.remove(new Square(move.to().file(), move.from().rank()));
    }

    public boolean isPathClear(Square from, Square to) {
        for (Square square = from.towards(to); !square.equals(to); square = square.towards(to))
            if (pieces.containsKey(square)) return false;
        return true;
    }

    public Square kingSquare(Color color) {
        return pieces.entrySet().stream()
                .filter(entry -> entry.getValue() == Piece.of(color, KING))
                .map(Map.Entry::getKey)
                .findFirst().orElseThrow();
    }

    /** The same board with a piece placed on that square. */
    public Board with(Square square, Piece piece) {
        Map<Square, Piece> next = new HashMap<>(pieces);
        next.put(square, piece);
        return new Board(next);
    }

    /** Nobody can checkmate: only the kings and one knight are left, or bishops that all move on the same square color. */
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
        return piece.type() == PAWN && (to.rank() == Rank.R1 || to.rank() == Rank.R8);
    }

    private static Piece promoted(Color color, PieceType promotion) {
        return Piece.of(color, promotion == null ? QUEEN : promotion);
    }

    private static int shadeOf(Square square) {
        return (square.file().value() + square.rank().value()) % 2;
    }
}
