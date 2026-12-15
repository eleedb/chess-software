package software.ulpgc.chess.architecture.domain.rules;

import software.ulpgc.chess.architecture.domain.model.*;
import software.ulpgc.chess.architecture.domain.rules.piecemoves.*;

import java.util.List;
import java.util.stream.Stream;

/**
 * Cada pieza se mueve según su tipo: la jugada es legal si la permite alguna de las reglas de {@code piecemoves}.
 * Para añadir un movimiento basta con crear su regla y ponerla en la lista que le corresponda.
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

    /** Si alguna pieza de {@code attacker} podría capturar en esa casilla (sin mirar si deja a su rey en jaque). */
    public static boolean isAttacked(Board board, Square square, Color attacker) {
        // Con una pieza rival en la casilla, los peones cuentan por su captura en diagonal y no por su avance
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

    /** Las que no sirven para atacar una casilla. */
    private static List<Rule> specialRules(Position position) {
        return List.of(
                new CastlingRule(position),
                new EnPassantRule(position));
    }
}
