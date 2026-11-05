package software.ulpgc.chess.architecture.domain.model;

public record Move (Square squareFrom, Square squareTo, Color playerColor, PieceType promotionPiece){
    public Move(Square squareFrom, Square squareTo, Color playerColor) {
        this(squareFrom, squareTo, playerColor, null);
    }
}
