package software.ulpgc.chess.architecture.domain.service.rules;

import software.ulpgc.chess.architecture.domain.service.MoveValidator;
import software.ulpgc.chess.architecture.domain.service.Rule;
import software.ulpgc.chess.architecture.model.*;

public class CastlingRule implements Rule {
    private final MoveValidator rulesEngine;
    private final Board board;
    private final State state;

    public CastlingRule(MoveValidator rulesEngine) {
        this.rulesEngine = rulesEngine;
        this.board = rulesEngine.getBoard();
        this.state = rulesEngine.getState();
    }

    @Override
    public boolean checkRule(Move move) {
        Piece sourcePiece = board.pieceAt(move.squareFrom());
        // Si no es un rey o no es un intento de enroque, esta regla aprueba el paso (deja que otras reglas lo evalúen)
        if (sourcePiece == null || sourcePiece.type() != PieceType.KING || !isCastlingAttempt(move)) {
            return true;
        }

        Color color = move.playerColor();
        boolean isKingside = move.squareTo().file() == File.G;

        if (!hasCastlingRight(state, color, isKingside) || rulesEngine.isInCheck(board, color, state)) {
            return false;
        }

        int rank = (color == Color.WHITE) ? 1 : 8;
        Square passSquare = new Square(isKingside ? File.F : File.D, Rank.from((char)('0' + rank)));
        Square destSquare = move.squareTo();

        if (!isPathClearForCastling(board, color, isKingside)) return false;
        if (rulesEngine.isSquareAttacked(board, passSquare, getOppositeColor(color), state)) return false;
        if (rulesEngine.isSquareAttacked(board, destSquare, getOppositeColor(color), state)) return false;

        return true;
    }

    private boolean isCastlingAttempt(Move move) {
        int fileDiff = Math.abs(move.squareTo().file().value() - move.squareFrom().file().value());
        return fileDiff == 2 && move.squareFrom().rank() == move.squareTo().rank();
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
}