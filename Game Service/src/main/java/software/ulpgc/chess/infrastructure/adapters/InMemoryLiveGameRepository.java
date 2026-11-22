package software.ulpgc.chess.infrastructure.adapters;

import software.ulpgc.chess.architecture.model.live.LiveGame;
import software.ulpgc.chess.architecture.ports.LiveGameRepository;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Las partidas en vivo solo existen en memoria mientras hay alguien conectado; lo que hay que conservar se guarda en GameStore. */
public class InMemoryLiveGameRepository implements LiveGameRepository {
    private final Map<String, LiveGame> games = new ConcurrentHashMap<>();

    @Override
    public Optional<LiveGame> find(String gameId) {
        return Optional.ofNullable(games.get(gameId));
    }

    @Override
    public boolean addIfAbsent(LiveGame game) {
        return games.putIfAbsent(game.gameId(), game) == null;
    }

    @Override
    public void remove(String gameId) {
        games.remove(gameId);
    }

    @Override
    public Collection<LiveGame> all() {
        return List.copyOf(games.values());
    }
}
