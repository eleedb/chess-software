package software.ulpgc.player.architecture.operations;

import software.ulpgc.player.architecture.Operation;
import software.ulpgc.player.architecture.Response;
import software.ulpgc.player.architecture.model.Player;
import software.ulpgc.player.architecture.ports.PlayerRepository;
import software.ulpgc.player.architecture.ports.UserDirectory;

import java.time.Instant;
import java.util.Optional;

/** Convierte a un usuario en jugador. Es idempotente: si ya lo era, devuelve el jugador existente. */
public class RegisterPlayerOperation implements Operation {
    private final PlayerRepository players;
    private final UserDirectory users;

    public RegisterPlayerOperation(PlayerRepository players, UserDirectory users) {
        this.players = players;
        this.users = users;
    }

    @Override
    public Output execute(Input input) {
        String id = input.get("id");
        Optional<Player> existing = players.findById(id);
        if (existing.isPresent()) return Response.ok(existing.get());
        if (!users.exists(id)) return Response.error(404, "No existe ningún usuario con ese id");

        Player player = new Player(id, Instant.now());
        players.save(player);
        return Response.created(player);
    }
}
