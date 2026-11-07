package software.ulpgc.chess.architecture.domain.service.rules;

import software.ulpgc.chess.architecture.domain.model.*;
import software.ulpgc.chess.architecture.domain.service.rules.*;

import java.util.List;

public class ChessRulesEngine {

    private final List<Rule> rules;
    private final PieceMovementRule pieceMovementRule;

    public ChessRulesEngine() {
        this.pieceMovementRule = new PieceMovementRule();
        this.rules = List.of(
                new OwnershipRule(),
                new TargetSquareRule(),
                new CastlingRule(this),
                pieceMovementRule,
                new SelfCheckRule(this)
        );
    }

    public boolean isValidMove(Board board, Move move, Color turn, State state) {
        for (Rule rule : rules) {
            if (!rule.checkRule(board, move, turn, state)) {
                return false;
            }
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

    public boolean isSquareAttacked(Board board, Square targetSquare, Color attackerColor, State state){
        for (Rank rank : Rank.values()) {
            for (File file : File.values()) {
                Square attackerSquare = new Square(file, rank);
                Piece piece = board.pieceAt(attackerSquare);

                if (piece != null && piece.color() == attackerColor) {
                    if (pieceMovementRule.validatePieceMovement(board, piece, new Move(attackerSquare, targetSquare, attackerColor), state)){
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
        if (pieces.size() == 2) return true;
        if (pieces.size() == 3) {
            return pieces.stream().anyMatch(p -> p.type() == PieceType.BISHOP || p.type() == PieceType.KNIGHT);
        }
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
                            if (isValidMove(board, move, color, state)) {
                                return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }

    public boolean isDraw(Board board, Color color, State state) {
        DrawRule drawRule = new DrawRule(this);
        return drawRule.checkRule(board, null, color, state);
    }
}