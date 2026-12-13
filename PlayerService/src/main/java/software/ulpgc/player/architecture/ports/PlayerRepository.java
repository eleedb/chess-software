package software.ulpgc.player.architecture.ports;

import software.ulpgc.player.architecture.model.Player;

import java.util.List;
import java.util.Optional;

/** Solo altas y consultas: los jugadores no se borran nunca. */
public interface PlayerRepository {
    Optional<Player> findById(String id);

    List<Player> findAll();

    void save(Player player);
}
