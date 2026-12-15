package software.ulpgc.match.architecture.ports;

import software.ulpgc.match.architecture.model.Room;

import java.util.Optional;

public interface RoomRepository {
    Optional<Room> findByCode(String code);

    /** Returns false if a room with that code already exists. */
    boolean add(Room room);

    void save(Room room);
}
