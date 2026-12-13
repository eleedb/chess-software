package tests;

import org.junit.jupiter.api.Test;
import software.ulpgc.player.architecture.Operation;
import software.ulpgc.player.architecture.model.Player;
import software.ulpgc.player.architecture.operations.RegisterPlayerOperation;
import software.ulpgc.player.architecture.ports.PlayerRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** El alta de un jugador, con el repositorio en memoria y un RegisterService simulado que solo conoce a "ana". */
class RegisterPlayerOperationTest {
    private final Map<String, Player> players = new HashMap<>();
    private final RegisterPlayerOperation register = new RegisterPlayerOperation(new InMemoryPlayers(), "ana"::equals);

    @Test void turnsAUserIntoAPlayer() {
        assertThat(register("ana").status()).isEqualTo(201);
        assertThat(players).containsOnlyKeys("ana");
    }

    @Test void isIdempotent() {
        Operation.Output first = register("ana"), second = register("ana");
        assertThat(second.status()).isEqualTo(200);
        assertThat(second.body()).isEqualTo(first.body());
        assertThat(players).hasSize(1);
    }

    @Test void rejectsUsersThatDoNotExist() {
        assertThat(register("nadie").status()).isEqualTo(404);
        assertThat(players).isEmpty();
    }

    private Operation.Output register(String id) {
        return register.execute(Map.of("id", id)::get);
    }

    private class InMemoryPlayers implements PlayerRepository {
        public Optional<Player> findById(String id) { return Optional.ofNullable(players.get(id)); }
        public List<Player> findAll() { return List.copyOf(players.values()); }
        public void save(Player player) { players.put(player.id(), player); }
    }
}
