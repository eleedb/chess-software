package software.ulpgc.chess.service;

import software.ulpgc.chess.model.Board;
import software.ulpgc.chess.model.Piece;
import software.ulpgc.chess.model.File;
import software.ulpgc.chess.model.Rank;
import software.ulpgc.chess.model.Square;

public class MovementExecuter {
    // cambio físico de las casillas
    //captura la pieza si existe en el destino y limpia el origen
    public Piece applyMove ( Board board, Square squareFrom, Square squareTo){
        Piece sourcePiece = board.getPieceAt(squareFrom);
        if(sourcePiece==null){
            throw new IllegalStateException("no hay ninguna pieza en la posicion de origen");
        }
        Piece capturedPiece = board.getPieceAt(squareTo);

        board.setPieceAt(squareTo, sourcePiece);
        board.removePieceAt(squareFrom);

        return capturedPiece;
    }
}
