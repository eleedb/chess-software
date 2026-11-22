package software.ulpgc.match.infrastructure.adapters.persistence;

import software.ulpgc.match.architecture.model.Match;
import software.ulpgc.match.architecture.ports.MatchRepository;
import software.ulpgc.match.infrastructure.adapters.json.JsonFileStore;

import java.util.List;
import java.util.Optional;

public class JsonFileMatchRepository implements MatchRepository {
    private final JsonFileStore<Match> store;

    public JsonFileMatchRepository(JsonFileStore<Match> store) {
        this.store = store;
    }

    @Override
    public void save(Match match) {
        store.put(match.id(), match);
    }

    @Override
    public Optional<Match> findById(String id) {
        return store.get(id);
    }

    @Override
    public List<Match> findByPlayer(String playerId) {
        return store.findAll(m -> m.involves(playerId));
    }

    @Override
    public Optional<Match> findByGame(String gameId) {
        return store.findFirst(m -> m.gameId().equalsIgnoreCase(gameId));
    }
}
