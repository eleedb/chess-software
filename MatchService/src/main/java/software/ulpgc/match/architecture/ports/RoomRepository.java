package software.ulpgc.match.architecture.ports;

import software.ulpgc.match.architecture.model.Room;

import java.util.Optional;

public interface RoomRepository {
    Optional<Room> findByCode(String code);

    /** Devuelve false si ya existe una sala con ese código. */
    boolean add(Room room);

    void save(Room room);
}
