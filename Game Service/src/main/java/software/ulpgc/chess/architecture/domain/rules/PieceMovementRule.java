package software.ulpgc.chess.architecture.domain.rules;

import software.ulpgc.chess.architecture.domain.model.*;
import software.ulpgc.chess.architecture.domain.rules.piecemoves.*;

import java.util.List;
import java.util.stream.Stream;

/**
 * Each piece moves according to its type: the move is legal if any of the {@code piecemoves} rules allows it.
 * To add a movement, just create its rule and put it in the corresponding list.
 */
public class PieceMovementRule implements Rule {
    private final List<Rule> rules;

    public PieceMovementRule(Position position) {
        this.rules = Stream.concat(standardRules(position).stream(), specialRules(position).stream()).toList();
    }

    @Override
    public boolean isLegal(Move move) {
        return rules.stream().anyMatch(rule -> rule.isLegal(move));
    }

    /** Whether any piece of {@code attacker} could capture on that square (ignoring whether it leaves its own king in check). */
    public static boolean isAttacked(Board board, Square square, Color attacker) {
        // With an enemy piece on the square, pawns count for their diagonal capture and not for their advance
        Board target = board.with(square, Piece.of(attacker.opposite(), PieceType.PAWN));
        List<Rule> rules = standardRules(new Position(target, State.initial(), attacker));
        return target.pieces().entrySet().stream()
                .filter(entry -> entry.getValue().color() == attacker)
                .map(entry -> new Move(entry.getKey(), square, null))
                .anyMatch(move -> rules.stream().anyMatch(rule -> rule.isLegal(move)));
    }

    public static boolean isInCheck(Board board, Color color) {
        return isAttacked(board, board.kingSquare(color), color.opposite());
    }

    private static List<Rule> standardRules(Position position) {
        return List.of(
                new PawnMovementRule(position),
                new KnightMovementRule(position),
                new BishopMovementRule(position),
                new RookMovementRule(position),
                new QueenMovementRule(position),
                new KingMovementRule(position));
    }

    /** Those that cannot be used to attack a square. */
    private static List<Rule> specialRules(Position position) {
        return List.of(
                new CastlingRule(position),
                new EnPassantRule(position));
    }
}
