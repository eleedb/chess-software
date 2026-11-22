package software.ulpgc.register.infrastructure.adapters.persistence;

import software.ulpgc.register.architecture.model.User;
import software.ulpgc.register.architecture.ports.UserRepository;
import software.ulpgc.register.infrastructure.adapters.json.JsonFileStore;

import java.util.Optional;

public class JsonFileUserRepository implements UserRepository {
    private final JsonFileStore<User> store;

    public JsonFileUserRepository(JsonFileStore<User> store) {
        this.store = store;
    }

    @Override
    public Optional<User> findById(String id) {
        return store.get(id);
    }

    @Override
    public boolean add(User user) {
        synchronized (store) {
            if (store.findFirst(user::conflictsWith).isPresent()) return false;
            store.put(user.id(), user);
            return true;
        }
    }

    @Override
    public boolean remove(String id) {
        return store.remove(id);
    }
}
