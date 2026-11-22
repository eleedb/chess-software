package software.ulpgc.chess.architecture.ports;

import software.ulpgc.chess.architecture.model.live.LiveGame;

import java.util.Collection;
import java.util.Optional;

/** Partidas que se están jugando ahora mismo en tiempo real, indexadas por id de partida. */
public interface LiveGameRepository {
    Optional<LiveGame> find(String gameId);

    /** Devuelve false si ya hay una partida en vivo con ese id. */
    boolean addIfAbsent(LiveGame game);

    void remove(String gameId);

    Collection<LiveGame> all();
}
