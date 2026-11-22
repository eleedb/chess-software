package software.ulpgc.match.architecture.ports;

import software.ulpgc.match.architecture.model.Room;

import java.util.Optional;

public interface RoomRepository {
    Optional<Room> findByCode(String code);

    /** Devuelve false si ya existe una sala con ese código. */
    boolean addIfAbsent(Room room);

    /** Sustituye la sala solo si sigue siendo {@code expected} (evita pisar cambios concurrentes). */
    boolean replace(Room expected, Room updated);
}
