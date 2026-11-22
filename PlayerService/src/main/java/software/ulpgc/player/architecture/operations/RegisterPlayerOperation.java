package software.ulpgc.player.architecture.operations;

import software.ulpgc.player.architecture.Operation;
import software.ulpgc.player.architecture.Response;
import software.ulpgc.player.architecture.domain.exception.ServiceUnavailableException;
import software.ulpgc.player.architecture.model.Player;
import software.ulpgc.player.architecture.ports.PlayerRepository;
import software.ulpgc.player.architecture.ports.UserDirectory;

import java.time.Clock;
import java.util.Optional;

/**
 * Convierte a un usuario en jugador. Es idempotente (PUT): si ya era jugador devuelve 200,
 * si es nuevo 201. Lo invoca MatchService al crear una partida.
 */
public class RegisterPlayerOperation implements Operation {
    private final PlayerRepository players;
    private final UserDirectory users;
    private final Clock clock;

    public RegisterPlayerOperation(PlayerRepository players, UserDirectory users, Clock clock) {
        this.players = players;
        this.users = users;
        this.clock = clock;
    }

    @Override
    public Output execute(Input input) {
        String id = input.get("id");
        if (id == null || id.isBlank()) return Response.error(400, "Falta id");

        Optional<Player> existing = players.findById(id);
        if (existing.isPresent()) return Response.ok(PlayerView.of(existing.get()));

        try {
            if (!users.exists(id)) return Response.error(404, "No existe ningún usuario con ese id");
        } catch (ServiceUnavailableException e) {
            return Response.error(503, "No se pudo comprobar el usuario, inténtalo más tarde");
        }
        Player player = new Player(id, clock.instant());
        if (!players.addIfAbsent(player)) // otra petición lo registró a la vez
            return Response.ok(PlayerView.of(players.findById(id).orElse(player)));
        return Response.created(PlayerView.of(player));
    }
}
