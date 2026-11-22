package software.ulpgc.chess.architecture.ports;

import software.ulpgc.chess.architecture.model.live.Players;

import java.util.Optional;

/**
 * Puerto hacia MatchService, dueño de la relación "quién juega qué partida".
 * GameService no guarda los jugadores: se los pregunta a MatchService.
 */
public interface MatchDirectory {
    Optional<Players> playersOf(String gameId);
}
