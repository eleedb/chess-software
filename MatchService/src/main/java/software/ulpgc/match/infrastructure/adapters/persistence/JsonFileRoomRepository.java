package software.ulpgc.match.infrastructure.adapters.persistence;

import software.ulpgc.match.architecture.model.Room;
import software.ulpgc.match.architecture.ports.RoomRepository;
import software.ulpgc.match.infrastructure.adapters.json.JsonFileStore;

import java.util.Optional;

public class JsonFileRoomRepository implements RoomRepository {
    private final JsonFileStore<Room> store;

    public JsonFileRoomRepository(JsonFileStore<Room> store) {
        this.store = store;
    }

    @Override
    public Optional<Room> findByCode(String code) {
        return store.get(code);
    }

    @Override
    public boolean addIfAbsent(Room room) {
        return store.putIfAbsent(room.code(), room);
    }

    @Override
    public boolean replace(Room expected, Room updated) {
        synchronized (store) {
            if (!store.get(expected.code()).map(expected::equals).orElse(false)) return false;
            store.put(updated.code(), updated);
            return true;
        }
    }
}
