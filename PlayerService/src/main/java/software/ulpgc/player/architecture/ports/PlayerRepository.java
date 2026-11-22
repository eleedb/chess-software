package software.ulpgc.player.architecture.ports;

import software.ulpgc.player.architecture.model.Player;

import java.util.List;
import java.util.Optional;

/** Solo altas y consultas: por diseño no existe operación de borrado. */
public interface PlayerRepository {
    Optional<Player> findById(String id);

    List<Player> findAll();

    /** Devuelve false si el jugador ya existía. */
    boolean addIfAbsent(Player player);
}
