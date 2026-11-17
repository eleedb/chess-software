package software.ulpgc.chess.architecture.model;


import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import static java.util.Map.*;
import static software.ulpgc.chess.architecture.model.Piece.*;

public class Board {
    private final Map<Square, Piece> pieces;

    public Board(Map<Square, Piece> pieces) {
        this.pieces = Map.copyOf(pieces);
    }

    public static Board initial(){
        return new Board(initalMap());
    }

    private static Map<Square, Piece> initalMap() {
        return Map.ofEntries(
                // Rank 1 - White pieces
                entry(Square.from("a1"), WhiteRook),
                entry(Square.from("b1"), WhiteKnight),
                entry(Square.from("c1"), WhiteBishop),
                entry(Square.from("d1"), WhiteQueen),
                entry(Square.from("e1"), WhiteKing),
                entry(Square.from("f1"), WhiteBishop),
                entry(Square.from("g1"), WhiteKnight),
                entry(Square.from("h1"), WhiteRook),
                // Rank 2 - White pawns
                entry(Square.from("a2"), WhitePawn),
                entry(Square.from("b2"), WhitePawn),
                entry(Square.from("c2"), WhitePawn),
                entry(Square.from("d2"), WhitePawn),
                entry(Square.from("e2"), WhitePawn),
                entry(Square.from("f2"), WhitePawn),
                entry(Square.from("g2"), WhitePawn),
                entry(Square.from("h2"), WhitePawn),
                // Rank 7 - black pawns
                entry(Square.from("a7"), BlackPawn),
                entry(Square.from("b7"), BlackPawn),
                entry(Square.from("c7"), BlackPawn),
                entry(Square.from("d7"), BlackPawn),
                entry(Square.from("e7"), BlackPawn),
                entry(Square.from("f7"), BlackPawn),
                entry(Square.from("g7"), BlackPawn),
                entry(Square.from("h7"), BlackPawn),
                // Rank 8 - black pieces
                entry(Square.from("a8"), BlackRook),
                entry(Square.from("b8"), BlackKnight),
                entry(Square.from("c8"), BlackBishop),
                entry(Square.from("d8"), BlackQueen),
                entry(Square.from("e8"), BlackKing),
                entry(Square.from("f8"), BlackBishop),
                entry(Square.from("g8"), BlackKnight),
                entry(Square.from("h8"), BlackRook)
        );
    }

    public Board move(Square from, Square to) {
        return move(from, to, null, null);
    }

    public Board move(Square from, Square to, PieceType promotionType, Square enPassantTarget){
        Map<Square, Piece> updatedPieces = new HashMap<>(pieces);
        Piece movedPiece = updatedPieces.remove(from);
        if(movedPiece != null){
            checkCastling(movedPiece, from, to, updatedPieces);
            Piece finalPiece = checkPromotion(movedPiece, to, promotionType);
            updatedPieces.put(to,finalPiece);
        }

        checkEnPassant(to, enPassantTarget, movedPiece, updatedPieces);

        return new Board(updatedPieces);
    }

    private void checkEnPassant(Square to, Square enPassantTarget, Piece movedPiece, Map<Square, Piece> updatedPieces) {
        if (movedPiece.type() == PieceType.PAWN && to.equals(enPassantTarget) && pieces.get(to) == null) {
            Rank victimRank = (movedPiece.color() == Color.WHITE)
                    ? Rank.from((char) (to.rank().value() - 1 + '0'))
                    : Rank.from((char) (to.rank().value() + 1 + '0'));
            Square victimSquare = new Square(to.file(), victimRank);
            updatedPieces.remove(victimSquare);
        }
    }

    private void checkCastling(Piece movedPiece, Square from, Square to, Map<Square, Piece> updatedPieces) {
        if (movedPiece.type() == PieceType.KING && Math.abs(to.file().value() - from.file().value()) == 2) {
            executeCastlingRookMove(updatedPieces, movedPiece.color(), to.file() == File.G);
        }
    }

    private void executeCastlingRookMove(Map<Square, Piece> updatedPieces, Color color, boolean isKingside) {
        Rank rank = (color == Color.WHITE) ? Rank.R1 : Rank.R8;
        Square rookFrom = new Square(isKingside ? File.H : File.A, rank);
        Square rookTo = new Square(isKingside ? File.F : File.D, rank);

        Piece rook = updatedPieces.remove(rookFrom);
        if (rook != null) {
            updatedPieces.put(rookTo, rook);
        }
    }

    private Piece checkPromotion(Piece movedPiece, Square to, PieceType promotionType) {
        if (isPromotion(movedPiece, to)) {
            Piece promotedPiece = getPromotedPiece(movedPiece.color(), promotionType);
            return promotedPiece;
        }
        return movedPiece;
    }

    private Piece getPromotedPiece(Color color, PieceType type) {
        PieceType promotion = (type != null) ? type : PieceType.QUEEN;
        boolean white = (color == Color.WHITE);
        return switch (promotion) {
            case ROOK -> white ? Piece.WhiteRook : Piece.BlackRook;
            case KNIGHT -> white ? Piece.WhiteKnight : Piece.BlackKnight;
            case BISHOP -> white ? Piece.WhiteBishop : Piece.BlackBishop;
            default -> white ? Piece.WhiteQueen : Piece.BlackQueen;
        };
    }

    private boolean isPromotion(Piece piece, Square to) {
        if (piece.type() != PieceType.PAWN) return false;
        return (piece.color() == Color.WHITE && to.rank() == Rank.R8) ||
                (piece.color() == Color.BLACK && to.rank() == Rank.R1);

    }


    public Piece pieceAt(File file, Rank rank) {
        return pieceAt(new Square(file, rank));
    }

    public Piece pieceAt(Square square) {
        return pieces.get(square);
    }

    public Piece pieceAt(String square) {
        return pieceAt(Square.from(square));
    }

    public Map<Square, Piece> pieces() {
        return pieces;
    }

    public boolean isPathClear(Square from, Square to) {
        if (from.equals(to)) {
            return true;
        }

        Square next = from.towards(to);
        return next.equals(to) || pieceAt(next).isEmpty() && isPathClear(next, to);
    }

    @Override
    public boolean equals(Object obj) {
        if (obj == this) return true;
        if (obj == null || obj.getClass() != this.getClass()) return false;
        var that = (Board) obj;
        return Objects.equals(this.pieces, that.pieces);
    }

    @Override
    public int hashCode() {
        return Objects.hash(pieces);
    }

    @Override
    public String toString() {
        return "Board[" +
                "pieces=" + pieces + ']';
    }

}
