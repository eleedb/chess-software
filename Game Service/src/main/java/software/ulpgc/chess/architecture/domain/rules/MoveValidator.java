package software.ulpgc.chess.architecture.domain.rules;

import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.model.Position;
import software.ulpgc.chess.architecture.domain.model.Square;

import java.util.List;

/**
 * Valida las jugadas de una posición: una jugada es legal si la permiten todas las reglas.
 * Para añadir una regla basta con añadirla a la lista.
 */
public class MoveValidator {
    private final Position position;
    private final List<Rule> rules;

    public MoveValidator(Position position) {
        this.position = position;
        this.rules = List.of(
                new DifferentSquareRule(),
                new OwnershipRule(position),
                new TargetSquareRule(position),
                new PieceMovementRule(position),
                new SelfCheckRule(position));
    }

    public boolean isLegal(Move move) {
        return rules.stream().allMatch(rule -> rule.isLegal(move));
    }

    public boolean isInCheck() {
        return PieceMovementRule.isInCheck(position.board(), position.turn());
    }

    public List<Square> legalTargets(Square from) {
        return Square.ALL.stream().filter(to -> isLegal(new Move(from, to, null))).toList();
    }

    public boolean hasLegalMoves() {
        return position.board().pieces().keySet().stream().anyMatch(from ->
                Square.ALL.stream().anyMatch(to -> isLegal(new Move(from, to, null))));
    }
}
