package software.ulpgc.chess.architecture.domain.service.rules;

import software.ulpgc.chess.architecture.domain.service.MoveValidator;
import software.ulpgc.chess.architecture.domain.service.Rule;
import software.ulpgc.chess.architecture.model.*;

public class PieceMovementRule implements Rule {
    private final MoveValidator rulesEngine;
    private final Board board;
    private final Color turn;
    private final State state;

    public PieceMovementRule(MoveValidator rulesEngine) {
        this.rulesEngine = rulesEngine;
        this.board = rulesEngine.getBoard();
        this.turn = rulesEngine.getTurn();
        this.state = rulesEngine.getState();
    }
    @Override
    public boolean checkRule(Move move) {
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
                return (move.squareFrom().file() == move.squareTo().file() || move.squareFrom().rank() == move.squareTo().rank()) && board.isPathClear(move.squareFrom(), move.squareTo());
            }
            case KNIGHT -> {
                return (deltaFile == 1 && deltaRank == 2) || (deltaFile == 2 && deltaRank == 1);
            }
            case BISHOP -> {
                return (deltaFile == deltaRank) && board.isPathClear(move.squareFrom(), move.squareTo());
            }
            case QUEEN -> {
                return (move.squareFrom().file() == move.squareTo().file() || move.squareFrom().rank() == move.squareTo().rank() || deltaFile == deltaRank) && board.isPathClear(move.squareFrom(), move.squareTo());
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
                        return targetPiece == null && board.isPathClear(move.squareFrom(), move.squareTo());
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

    public boolean attacks(Board board, Piece piece, Square from, Square to) {
        if (from.equals(to)) return false;
        if (piece.type() == PieceType.PAWN) {
            int dir = piece.color() == Color.WHITE ? 1 : -1;
            return Math.abs(to.file().value() - from.file().value()) == 1
                    && to.rank().value() - from.rank().value() == dir;
        }
        return validatePieceMovement(board, piece, new Move(from, to, piece.color()), state);
    }

}