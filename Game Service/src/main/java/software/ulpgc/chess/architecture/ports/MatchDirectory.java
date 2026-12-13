package software.ulpgc.chess.architecture.ports;

import software.ulpgc.chess.architecture.domain.live.Players;

import java.util.Optional;

/** Puerto hacia MatchService, que es quien sabe qué usuarios juegan cada partida. */
public interface MatchDirectory {
    Optional<Players> playersOf(String gameId);
}
