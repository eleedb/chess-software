package software.ulpgc.chess.architecture.domain.rules;

import software.ulpgc.chess.architecture.domain.model.Move;

/** La casilla de origen y la de destino tienen que ser distintas. */
public class DifferentSquareRule implements Rule {

    @Override
    public boolean isLegal(Move move) {
        return !move.from().equals(move.to());
    }
}
