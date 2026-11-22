package software.ulpgc.player.infrastructure.adapters.persistence;

import software.ulpgc.player.architecture.model.Player;
import software.ulpgc.player.architecture.ports.PlayerRepository;
import software.ulpgc.player.infrastructure.adapters.json.JsonFileStore;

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
        return store.values();
    }

    @Override
    public boolean addIfAbsent(Player player) {
        return store.putIfAbsent(player.id(), player);
    }
}
