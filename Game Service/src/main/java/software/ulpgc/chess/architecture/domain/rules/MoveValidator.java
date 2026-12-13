package software.ulpgc.chess.architecture.domain.rules;

import software.ulpgc.chess.architecture.domain.model.Board;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.model.Square;
import software.ulpgc.chess.architecture.domain.model.State;

import java.util.List;

/** Una jugada es legal si la permiten todas las reglas. Para añadir una regla basta con añadirla a la lista. */
public class MoveValidator {
    private final List<Rule> rules = List.of(
            new OwnershipRule(),
            new TargetSquareRule(),
            new CastlingRule(),
            new PieceMovementRule(),
            new SelfCheckRule());

    public boolean isLegal(Move move, Board board, State state) {
        return rules.stream().allMatch(rule -> rule.allows(move, board, state));
    }

    public List<Square> legalTargets(Square from, Board board, State state) {
        return Square.ALL.stream().filter(to -> isLegal(new Move(from, to, null), board, state)).toList();
    }

    public boolean hasLegalMoves(Board board, State state) {
        return board.pieces().keySet().stream().anyMatch(from ->
                Square.ALL.stream().anyMatch(to -> isLegal(new Move(from, to, null), board, state)));
    }
}
