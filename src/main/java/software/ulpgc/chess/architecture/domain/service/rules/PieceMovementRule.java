package software.ulpgc.chess.architecture.domain.service.rules;

import software.ulpgc.chess.architecture.domain.model.*;

public class PieceMovementRule implements Rule {

    @Override
    public boolean checkRule(Board board, Move move, Color turn, State state) {
        Piece sourcePiece = board.pieceAt(move.squareFrom());
        if (sourcePiece == null) return false;

        // Si es un intento de enroque, lo gestiona CastlingRule, aquí devolvemos true para que continúe
        if (sourcePiece.type() == PieceType.KING && isCastlingAttempt(move)) {
            return true;
        }

        return validatePieceMovement(board, sourcePiece, move, state);
    }

    private boolean isCastlingAttempt(Move move) {
        int fileDiff = Math.abs(move.squareTo().file().value() - move.squareFrom().file().value());
        return fileDiff == 2 && move.squareFrom().rank() == move.squareTo().rank();
    }

    public boolean validatePieceMovement(Board board, Piece piece, Move move, State state){
        int deltaFile = Math.abs(move.squareTo().file().value() - move.squareFrom().file().value());
        int deltaRank = Math.abs(move.squareTo().rank().value() - move.squareFrom().rank().value());

        switch(piece.type()){
            case ROOK -> {
                return (move.squareFrom().file() == move.squareTo().file() || move.squareFrom().rank() == move.squareTo().rank()) && isPathClear(board, move.squareFrom(), move.squareTo());
            }
            case KNIGHT -> {
                return (deltaFile == 1 && deltaRank == 2) || (deltaFile == 2 && deltaRank == 1);
            }
            case BISHOP -> {
                return (deltaFile == deltaRank) && isPathClear(board, move.squareFrom(), move.squareTo());
            }
            case QUEEN -> {
                return (move.squareFrom().file() == move.squareTo().file() || move.squareFrom().rank() == move.squareTo().rank() || deltaFile == deltaRank) && isPathClear(board, move.squareFrom(), move.squareTo());
            }
            case KING -> {
                return deltaFile <= 1 && deltaRank <= 1 && (deltaFile + deltaRank > 0);
            }
            case PAWN -> {
                int direction = (piece.color() == Color.WHITE) ? 1 : -1;
                int startRank = (piece.color() == Color.WHITE) ? 2 : 7;
                int fileDiff = move.squareTo().file().value() - move.squareFrom().file().value();
                int rankDiff = move.squareTo().rank().value() - move.squareFrom().rank().value();
                Piece targetPiece = board.pieceAt(move.squareTo());

                if(fileDiff == 0){
                    if(rankDiff == direction) return targetPiece == null;
                    if(move.squareFrom().rank().value() == startRank && rankDiff == 2 * direction) {
                        return targetPiece == null && isPathClear(board, move.squareFrom(), move.squareTo());
                    }
                    return false;
                }
                // Si es un movimiento diagonal, el peón ATACA esa diagonal (útil para jaques y capturas)
                if(Math.abs(fileDiff) == 1 && rankDiff == direction){
                    if (targetPiece != null) return true;
                    return move.squareTo().equals(state.enPassantSquare()) && isValidEnPassant(board, state, move);
                }
                return false;
            }
        }
        return false;
    }

    public boolean isValidEnPassant(Board board, State state, Move move) {
        Piece piece = board.pieceAt(move.squareFrom());
        Square target = move.squareTo();
        Square epSquare = state.enPassantSquare();

        if (epSquare == null || !target.equals(epSquare)) return false;

        int fileDiff = Math.abs(move.squareTo().file().value() - move.squareFrom().file().value());
        int rankDiff = move.squareTo().rank().value() - move.squareFrom().rank().value();

        if (fileDiff == 1) {
            if (piece.color() == Color.WHITE && rankDiff == 1) return true;
            if (piece.color() == Color.BLACK && rankDiff == -1) return true;
        }

        return false;
    }

    public boolean isPathClear(Board board, Square squareFrom, Square squareTo){
        int fileStep = Integer.compare(squareTo.file().value(), squareFrom.file().value());
        int rankStep = Integer.compare(squareTo.rank().value(), squareFrom.rank().value());

        int currentFile = squareFrom.file().value() + fileStep;
        int currentRank = squareFrom.rank().value() + rankStep;

        while (currentFile != squareTo.file().value() || currentRank != squareTo.rank().value()) {
            Square currentSquare = new Square(File.from((char) ('a'+currentFile-1)), Rank.from((char) ('1'+currentRank-1)));

            if (board.pieceAt(currentSquare) != null) {
                return false;
            }
            currentFile += fileStep;
            currentRank += rankStep;
        }
        return true;
    }
}