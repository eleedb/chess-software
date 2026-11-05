package software.ulpgc.chess.architecture.domain.service;

import software.ulpgc.chess.architecture.domain.model.*;

public class ChessRulesEngine {

    public boolean isValidMove(Board board, Move move, Color turn, State state){
        if(move.playerColor() != turn){
            return false;
        }

        Piece sourcePiece = board.pieceAt(move.squareFrom());
        if(sourcePiece == null || sourcePiece.color() != move.playerColor()){
            return false;
        }

        if(sourcePiece.type() == PieceType.KING && isCastlingAttempt(move)){
            return isValidCastling(board,move, state);
        }

        return isValidRegularMove(board, move, state);

    }

    private boolean isValidCastling(Board board, Move move,State state) {
        Color color = move.playerColor();
        boolean isKingside = move.squareTo().file() == File.G;

        if (!hasCastlingRight(state, color, isKingside) || isInCheck(board, color, state) ) return false;

        int rank = (color == Color.WHITE) ? 1 : 8;
        Square passSquare = new Square(isKingside ? File.F : File.D, Rank.from((char)('0' + rank)));
        Square destSquare = move.squareTo();

        if (!isPathClearForCastling(board, color, isKingside)) return false;

        if (isSquareAttacked(board, passSquare, getOppositeColor(color), state)) return false;
        if (isSquareAttacked(board, destSquare, getOppositeColor(color), state)) return false;

        return true;
    }

    private boolean hasCastlingRight(State state, Color color, boolean isKingside) {
        if (color == Color.WHITE) {
            return isKingside ? state.whiteCanCastleKingSide() : state.whiteCanCastleQueenSide();
        } else {
            return isKingside ? state.blackCanCastleKingSide() : state.blackCanCastleQueenSide();
        }
    }

    private boolean isPathClearForCastling(Board board, Color color, boolean isKingside) {
        Rank rank = (color == Color.WHITE) ? Rank.R1 : Rank.R8;
        if (isKingside) {
            return board.pieceAt(new Square(File.F, rank)) == null &&
                    board.pieceAt(new Square(File.G, rank)) == null;
        } else {
            return board.pieceAt(new Square(File.B, rank)) == null &&
                    board.pieceAt(new Square(File.C, rank)) == null &&
                    board.pieceAt(new Square(File.D, rank)) == null;
        }
    }

    private Color getOppositeColor(Color color) {
        return (color == Color.WHITE) ? Color.BLACK : Color.WHITE;
    }

    private boolean isCastlingAttempt(Move move) {
        int fileDiff = Math.abs(move.squareTo().file().value() - move.squareFrom().file().value());
        return fileDiff == 2 && move.squareFrom().rank() == move.squareTo().rank();
    }

    private boolean isValidRegularMove(Board board, Move move, State state) {
        Piece sourcePiece = board.pieceAt(move.squareFrom());
        Piece targetPiece = board.pieceAt(move.squareTo());
        if(targetPiece != null && targetPiece.color() == move.playerColor()){
            return false;
        }

        if (!validatePieceMovement(board, sourcePiece, move, state)) {
            return false;
        }

        // 2. Validar que el movimiento NO deje al propio rey en jaque
        Board nextBoard = board.move(move.squareFrom(), move.squareTo(), move.promotionPiece(), state.enPassantSquare());
        if (isInCheck(nextBoard, move.playerColor(), state)) {
            return false; // Ilegal: expone o deja al rey en jaque
        }

        return true;
    }

    public boolean validatePieceMovement(Board board, Piece piece, Move move, State state){
        int deltaFile = Math.abs(move.squareTo().file().value() - move.squareFrom().file().value());
        int deltaRank = Math.abs(move.squareTo().rank().value() - move.squareFrom().rank().value());

        switch(piece.type()){
            case ROOK -> {
                //torre
                return (move.squareFrom().file() == move.squareTo().file() || move.squareFrom().rank() == move.squareTo().rank()) && isPathClear(board, move.squareFrom(), move.squareTo());
            }
            case KNIGHT -> {
                //caballo
                return (deltaFile == 1 && deltaRank == 2) || (deltaFile == 2 && deltaRank == 1);
            }
            case BISHOP -> {
                //alfil
                return (deltaFile == deltaRank) && isPathClear(board, move.squareFrom(), move.squareTo());
            }
            case QUEEN -> {
                //reina
                return (move.squareFrom().file() == move.squareTo().file() || move.squareFrom().rank() == move.squareTo().rank() || deltaFile == deltaRank) && isPathClear(board, move.squareFrom(), move.squareTo());
            }
            case KING -> {
                //rey
                return deltaFile <= 1 && deltaRank <= 1  && (deltaFile + deltaRank > 0);
            }
            case PAWN -> {
                return validatePawnMove(board, piece,move, state);
            }
        }
        return false;
    }

    private boolean validatePawnMove(Board board, Piece pawn, Move move, State state){
        int direction = (pawn.color() == Color.WHITE) ? 1 : -1;
        int startRank = (pawn.color() == Color.WHITE) ? 2 : 7;

        int fileDiff = move.squareTo().file().value() - move.squareFrom().file().value();
        int rankDiff = move.squareTo().rank().value() - move.squareFrom().rank().value();

        Piece targetPiece = board.pieceAt(move.squareTo());

        //avanza hacia delante misma columna
        if(fileDiff == 0){
            //avanza 1 casilla
            if(rankDiff == direction){
                return targetPiece == null;
            }
            //avanza 2 casillas desde pos inicial
            if(move.squareFrom().rank().value() == startRank && rankDiff == 2 * direction){
                return targetPiece == null && isPathClear(board, move.squareFrom(), move.squareTo());
            }
            return false;
        }
        //captura diagonal (1 col izq/dch y 1 fila en la direccion del peon)
        if(Math.abs(fileDiff) == 1 && rankDiff == direction){
            if(targetPiece == null && move.squareTo() == state.enPassantSquare() && isValidEnPassant(board, state, move)){
                return true;
            }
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
            Square currentSquare = new Square(File.from((char) ('a'+currentFile-1)), Rank.from((char) ('1'+currentRank-1)));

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

    public boolean isSquareAttacked(Board board, Square targetSquare, Color attackerColor, State state ){
        for (Rank rank : Rank.values()) {
            for (File file : File.values()) {
                Square attackerSquare = new Square(file, rank);
                Piece piece = board.pieceAt(attackerSquare);

                if (piece != null && piece.color() == attackerColor) {
                    // Validar si la pieza puede moverse/atacar a targetSquare
                    if (validatePieceMovement(board, piece, new Move(attackerSquare, targetSquare, attackerColor), state) ){
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public boolean isInCheck(Board board, Color kingColor, State state) {
        Square kingSquare = findKingSquare(board, kingColor);
        if (kingSquare == null) return false;
        Color opponentColor = (kingColor == Color.WHITE) ? Color.BLACK : Color.WHITE;
        return isSquareAttacked(board, kingSquare, opponentColor, state);
    }

    public boolean isCheckmate(Board board, Color color, State state) {
        return isInCheck(board, color, state) && !hasLegalMoves(board, color, state);
    }

    public boolean isStalemate(Board board, Color color, State state) {
        return !isInCheck(board, color, state) && !hasLegalMoves(board, color, state);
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

    public boolean hasLegalMoves(Board board, Color color, State state) {
        for (Rank rank : Rank.values()) {
            for (File file : File.values()) {
                Square from = new Square(file, rank);
                Piece piece = board.pieceAt(from);
                if (piece != null && piece.color() == color) {
                    for (Rank targetRank : Rank.values()) {
                        for (File targetFile : File.values()) {
                            Square to = new Square(targetFile, targetRank);
                            Move move = new Move(from, to, color);
                            if (isValidMoveInternal(board, move, color, state)) {
                                return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }

    private boolean isValidMoveInternal(Board board, Move move, Color turn, State state) {
        Piece sourcePiece = board.pieceAt(move.squareFrom());
        if (sourcePiece == null || sourcePiece.color() != turn) return false;

        Piece targetPiece = board.pieceAt(move.squareTo());
        if (targetPiece != null && targetPiece.color() == turn) return false;

        if (!validatePieceMovement(board, sourcePiece,move, state)) {
            return false;
        }

        Board nextBoard = board.move(move.squareFrom(), move.squareTo(), move.promotionPiece(),state.enPassantSquare());
        return !isInCheck(nextBoard, turn, state);
    }

    public boolean isValidEnPassant(Board board, State state, Move move) {
        Piece piece = board.pieceAt(move.squareFrom());

        Square target = move.squareTo();
        Square epSquare = state.enPassantSquare();

        // Debe coincidir con la casilla enPassant activa
        if (epSquare == null || !target.equals(epSquare)) return false;

        // Movimiento diagonal del peón
        int fileDiff = Math.abs(move.squareTo().file().value() - move.squareFrom().file().value());
        int rankDiff = move.squareTo().rank().value() - move.squareFrom().rank().value();

        if (fileDiff == 1) {
            if (piece.color() == Color.WHITE && rankDiff == 1) return true;
            if (piece.color() == Color.BLACK && rankDiff == -1) return true;
        }

        return false;
    }
}

