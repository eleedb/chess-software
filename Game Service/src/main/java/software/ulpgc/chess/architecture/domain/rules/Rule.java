package software.ulpgc.chess.architecture.domain.rules;

import software.ulpgc.chess.architecture.domain.model.Move;

/** Una regla del ajedrez. Cada implementación recibe en su constructor la posición sobre la que decide. */
public interface Rule {
    boolean isLegal(Move move);
}
