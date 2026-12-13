package software.ulpgc.player.infrastructure.adapters.persistence;

import software.ulpgc.player.architecture.model.Player;
import software.ulpgc.player.architecture.ports.PlayerRepository;

import java.util.List;
import java.util.Optional;

public class JsonFilePlayerRepository implements PlayerRepository {
    private final JsonFileStore<Player> store;

    public JsonFilePlayerRepository(JsonFileStore<Player> store) {
        this.store = store;
    }

    @Override
    public Optional<Player> findById(String id) {
        return store.get(id);
    }

    @Override
    public List<Player> findAll() {
        return store.findAll(player -> true);
    }

    @Override
    public void save(Player player) {
        store.put(player.id(), player);
    }
}
