package software.ulpgc.chess.architecture.ports;

import software.ulpgc.chess.architecture.domain.live.Players;

import java.util.Optional;

/** Port to MatchService, which knows which users play each game. */
public interface MatchDirectory {
    Optional<Players> playersOf(String gameId);
}
