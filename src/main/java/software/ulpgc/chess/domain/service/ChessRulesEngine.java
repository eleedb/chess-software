package software.ulpgc.chess.domain.service;

import software.ulpgc.chess.domain.model.*;

public class ChessRulesEngine {

    public boolean isValidMove(Board board, Move move, Color turn){
        if(move.playerColor() != turn){
            return false;
        }

        Piece sourcePiece = board.pieceAt(move.squareFrom());
        if(sourcePiece == null){
            return false;
        }
        if (sourcePiece.color() != move.playerColor()){
            return false;
        }

        Piece targetPiece = board.pieceAt(move.squareTo());
        if(targetPiece != null && targetPiece.color() == move.playerColor()){
            return false;
        }

        if (!validatePieceMovement(board, sourcePiece, move.squareFrom(), move.squareTo())) {
            return false;
        }

        // 2. Validar que el movimiento NO deje al propio rey en jaque
        Board nextBoard = board.move(move.squareFrom(), move.squareTo(), move.promotionPiece());
        if (isInCheck(nextBoard, move.playerColor())) {
            return false; // Ilegal: expone o deja al rey en jaque
        }

        return true;
    }

    public boolean validatePieceMovement(Board board, Piece piece, Square squareFrom, Square squareTo){
        int deltaFile = Math.abs(squareTo.file().value() - squareFrom.file().value());
        int deltaRank = Math.abs(squareTo.rank().value() - squareFrom.rank().value());

        switch(piece.type()){
            case ROOK -> {
                //torre
                return (squareFrom.file() == squareTo.file() || squareFrom.rank() == squareTo.rank()) && isPathClear(board, squareFrom, squareTo);
            }
            case KNIGHT -> {
                //caballo
                return (deltaFile == 1 && deltaRank == 2) || (deltaFile == 2 && deltaRank == 1);
            }
            case BISHOP -> {
                //alfil
                return (deltaFile == deltaRank) && isPathClear(board, squareFrom, squareTo);
            }
            case QUEEN -> {
                //reina
                return (squareFrom.file() == squareTo.file() || squareFrom.rank() == squareTo.rank() || deltaFile == deltaRank) && isPathClear(board, squareFrom, squareTo);
            }
            case KING -> {
                //rey
                return deltaFile <= 1 && deltaRank <= 1  && (deltaFile + deltaRank > 0);
            }
            case PAWN -> {
                return validatePawnMove(board, piece, squareFrom, squareTo);
            }
        }
        return false;
    }

    private boolean validatePawnMove(Board board, Piece pawn, Square squareFrom, Square squareTo){
        int direction = (pawn.color() == Color.WHITE) ? 1 : -1;
        int startRank = (pawn.color() == Color.WHITE) ? 2 : 7;

        int fileDiff = squareTo.file().value() - squareFrom.file().value();
        int rankDiff = squareTo.rank().value() - squareFrom.rank().value();

        Piece targetPiece = board.pieceAt(squareTo);

        //avanza hacia delante misma columna
        if(fileDiff == 0){
            //avanza 1 casilla
            if(rankDiff == direction){
                return targetPiece == null;
            }
            //avanza 2 casillas desde pos inicial
            if(squareFrom.rank().value() == startRank && rankDiff == 2 * direction){
                return targetPiece == null && isPathClear(board, squareFrom, squareTo);
            }
            return false;
        }
        //captura diagonal (1 col izq/dch y 1 fila en la direccion del peon)
        if(Math.abs(fileDiff) == 1 && rankDiff == direction){
            return targetPiece != null;
        }
        return false;
    }

    public boolean isPathClear(Board board, Square squareFrom, Square squareTo){
        int fileStep = Integer.compare(squareTo.file().value(), squareFrom.file().value()); // Returns 1, 0, or -1
        int rankStep = Integer.compare(squareTo.rank().value(), squareFrom.rank().value()); // Returns 1, 0, or -1

        int currentFile = squareFrom.file().value() + fileStep;
        int currentRank = squareFrom.rank().value() + rankStep;

        while (currentFile != squareTo.file().value() || currentRank != squareTo.rank().value()) {
            Square currentSquare = new Square(File.from(Character.forDigit(currentFile, 10)), Rank.from(Character.forDigit(currentRank, 10)));

            if (board.pieceAt(currentSquare) != null) {
                return false; // Pieza bloqueando la trayectoria
            }

            currentFile += fileStep;
            currentRank += rankStep;
        }

        return true;
    }

    public Square findKingSquare(Board board, Color kingColor){
        for (Rank rank : Rank.values()) {
            for (File file : File.values()) {
                Square square = new Square(file, rank);
                Piece piece = board.pieceAt(square);
                if (piece != null && piece.type() == PieceType.KING && piece.color() == kingColor) {
                    return square;
                }
            }
        }
        return null;
    }

    public boolean isSquareAttacked(Board board, Square targetSquare, Color attackerColor ){
        for (Rank rank : Rank.values()) {
            for (File file : File.values()) {
                Square attackerSquare = new Square(file, rank);
                Piece piece = board.pieceAt(attackerSquare);

                if (piece != null && piece.color() == attackerColor) {
                    // Validar si la pieza puede moverse/atacar a targetSquare
                    if (validatePieceMovement(board, piece, attackerSquare, targetSquare)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public boolean isInCheck(Board board, Color kingColor) {
        Square kingSquare = findKingSquare(board, kingColor);
        if (kingSquare == null) return false;
        Color opponentColor = (kingColor == Color.WHITE) ? Color.BLACK : Color.WHITE;
        return isSquareAttacked(board, kingSquare, opponentColor);
    }

    public boolean isCheckmate(Board board, Color color) {
        return isInCheck(board, color) && !hasLegalMoves(board, color);
    }

    public boolean isStalemate(Board board, Color color) {
        return !isInCheck(board, color) && !hasLegalMoves(board, color);
    }

    public boolean isInsufficientMaterial(Board board) {
        var pieces = board.pieces().values();
        if (pieces.size() > 4) return false;

        // Solo reyes
        if (pieces.size() == 2) return true;

        // Rey + Alfil o Rey + Caballo vs Rey
        if (pieces.size() == 3) {
            return pieces.stream().anyMatch(p -> p.type() == PieceType.BISHOP || p.type() == PieceType.KNIGHT);
        }

        // Rey + Alfil vs Rey + Alfil (o combinaciones menores)
        if (pieces.size() == 4) {
            long bishops = pieces.stream().filter(p -> p.type() == PieceType.BISHOP).count();
            long knights = pieces.stream().filter(p -> p.type() == PieceType.KNIGHT).count();
            return bishops == 2 || knights == 2 || (bishops == 1 && knights == 1);
        }

        return false;
    }

    public boolean hasLegalMoves(Board board, Color color) {
        for (Rank rank : Rank.values()) {
            for (File file : File.values()) {
                Square from = new Square(file, rank);
                Piece piece = board.pieceAt(from);
                if (piece != null && piece.color() == color) {
                    for (Rank targetRank : Rank.values()) {
                        for (File targetFile : File.values()) {
                            Square to = new Square(targetFile, targetRank);
                            Move move = new Move(from, to, color);
                            if (isValidMoveInternal(board, move, color)) {
                                return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }

    private boolean isValidMoveInternal(Board board, Move move, Color turn) {
        Piece sourcePiece = board.pieceAt(move.squareFrom());
        if (sourcePiece == null || sourcePiece.color() != turn) return false;

        Piece targetPiece = board.pieceAt(move.squareTo());
        if (targetPiece != null && targetPiece.color() == turn) return false;

        if (!validatePieceMovement(board, sourcePiece, move.squareFrom(), move.squareTo())) {
            return false;
        }

        Board nextBoard = board.move(move.squareFrom(), move.squareTo(), move.promotionPiece());
        return !isInCheck(nextBoard, turn);
    }
}

