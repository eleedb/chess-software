package software.ulpgc.chess.architecture.domain.rules;

import software.ulpgc.chess.architecture.domain.model.Move;

/** A rule of chess. Each implementation receives in its constructor the position it decides on. */
public interface Rule {
    boolean isLegal(Move move);
}
