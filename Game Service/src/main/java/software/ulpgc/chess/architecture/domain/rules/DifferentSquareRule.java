package software.ulpgc.chess.architecture.domain.rules;

import software.ulpgc.chess.architecture.domain.model.Move;

/** The origin and target squares must be different. */
public class DifferentSquareRule implements Rule {

    @Override
    public boolean isLegal(Move move) {
        return !move.from().equals(move.to());
    }
}
