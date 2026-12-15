package software.ulpgc.chess.architecture.domain.model;

import java.util.Arrays;
import java.util.Map;
import java.util.HashMap;

import static software.ulpgc.chess.architecture.domain.model.Color.*;
import static software.ulpgc.chess.architecture.domain.model.PieceType.*;

public enum Piece {
    WhitePawn(WHITE, PAWN), WhiteRook(WHITE, ROOK), WhiteKnight(WHITE, KNIGHT),
    WhiteBishop(WHITE, BISHOP), WhiteQueen(WHITE, QUEEN), WhiteKing(WHITE, KING),
    BlackPawn(BLACK, PAWN), BlackRook(BLACK, ROOK), BlackKnight(BLACK, KNIGHT),
    BlackBishop(BLACK, BISHOP), BlackQueen(BLACK, QUEEN), BlackKing(BLACK, KING);

    private final Color color;
    private final PieceType type;

    Piece(Color color, PieceType type){
        this.color = color;
        this.type = type;
    }

    public static Piece of(Color color, PieceType type) {
        return Arrays.stream(values())
                .filter(piece -> piece.color == color && piece.type == type)
                .findFirst().orElseThrow();
    }

    public Color color(){return color;}
    public PieceType type(){ return type;}

    public String getSymbol() {
        String symbol = this.isWhite() ? "W":"B";
        Map<PieceType, String>  symbols = new HashMap<>(Map.of(
                PAWN, "PW", ROOK, "RK", KNIGHT, "KT",
                BISHOP,"BS", QUEEN,"QN", KING, "KG"));
        return symbol + symbols.get(this.type);
    }
    public boolean isWhite() {
        return color == WHITE;
    }
    public boolean isBlack() {return color == BLACK;}
}
