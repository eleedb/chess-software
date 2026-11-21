package software.ulpgc.chess.architecture.domain.service;

import software.ulpgc.chess.architecture.domain.service.rules.*;
import software.ulpgc.chess.architecture.model.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MoveValidator {

    private final List<Rule> rules;
    private final PieceMovementRule pieceMovementRule;
    private final Color turn;
    private final Board board;
    private final State state;

    public MoveValidator(Color turn, Board board, State state) {
        this.turn = turn;
        this.board = board;
        this.state = state;
        this.pieceMovementRule = new PieceMovementRule(this);
        this.rules = List.of(
                new OwnershipRule(this),
                new TargetSquareRule(this),
                new CastlingRule(this),
                pieceMovementRule,
                new SelfCheckRule(this)
        );
    }

    public boolean isValidMove(Move move) {
        for (Rule rule : rules) {
            if (!rule.checkRule(move)) {
                return false;
            }
        }
        return true;
    }

    public Square findKingSquare(Board board, Color kingColor){
        for (Map.Entry<Square, Piece> e : board.pieces().entrySet()) {
            Piece p = e.getValue();
            if (p.type() == PieceType.KING && p.color() == kingColor) return e.getKey();
        }
        return null;
    }

    public boolean isSquareAttacked(Board board, Square targetSquare, Color attackerColor){
        for (Map.Entry<Square, Piece> e : board.pieces().entrySet()) {
            Piece p = e.getValue();
            if (p.color() == attackerColor && pieceMovementRule.attacks(board, p, e.getKey(), targetSquare))
                return true;
        }
        return false;
    }

    public boolean isInCheck(Board board, Color kingColor) {
        Square kingSquare = findKingSquare(board, kingColor);
        if (kingSquare == null) return false;
        return isSquareAttacked(board, kingSquare, opposite(kingColor));
    }

    public boolean isInCheck(Color color) { return isInCheck(board, color); }

    public boolean isCheckmate(Color color) {
        return isInCheck(board, color) && !hasLegalMoves(color);
    }

    public boolean isStalemate(Board board, Color color, State state) {
        return !isInCheck(board, color) && !hasLegalMoves(color);
    }

    public boolean isInsufficientMaterial(Board board) {
        List<Map.Entry<Square, Piece>> minors = new ArrayList<>();
        for (Map.Entry<Square, Piece> e : board.pieces().entrySet()) {
            PieceType t = e.getValue().type();
            if (t == PieceType.KING) continue;
            if (t == PieceType.BISHOP || t == PieceType.KNIGHT) minors.add(e);
            else return false; // peón, torre o dama: hay material
        }
        if (minors.size() <= 1) return true; // R vs R, R+A vs R, R+C vs R
        boolean onlyBishops = minors.stream().allMatch(e -> e.getValue().type() == PieceType.BISHOP);
        if (!onlyBishops) return false;
        int shade = shade(minors.get(0).getKey());
        return minors.stream().allMatch(e -> shade(e.getKey()) == shade); // alfiles del mismo color
    }

    private int shade(Square s) { return (s.file().value() + s.rank().value()) % 2; }

    public boolean hasLegalMoves(Color color ) {
        for (Map.Entry<Square, Piece> e : board.pieces().entrySet()) {
            if (e.getValue().color() != color) continue;
            for (Rank r : Rank.values())
                for (File f : File.values())
                    if (isValidMove(new Move(e.getKey(), new Square(f, r), color))) return true;
        }
        return false;
    }

    public static Color opposite(Color c) { return c == Color.WHITE ? Color.BLACK : Color.WHITE; }

    public Board getBoard() {
        return board;
    }

    public Color getTurn() {
        return turn;
    }
    public  State getState() {
        return state;
    }
}