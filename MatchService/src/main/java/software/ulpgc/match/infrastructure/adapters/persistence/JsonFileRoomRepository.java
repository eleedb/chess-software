package software.ulpgc.match.infrastructure.adapters.persistence;

import software.ulpgc.match.architecture.model.Room;
import software.ulpgc.match.architecture.ports.RoomRepository;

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
    public boolean add(Room room) {
        return store.putIfAbsent(room.code(), room);
    }

    @Override
    public void save(Room room) {
        store.put(room.code(), room);
    }
}
