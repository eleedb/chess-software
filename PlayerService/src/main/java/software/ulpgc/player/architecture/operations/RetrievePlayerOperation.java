package software.ulpgc.player.architecture.operations;

import software.ulpgc.player.architecture.Operation;
import software.ulpgc.player.architecture.Response;
import software.ulpgc.player.architecture.ports.PlayerRepository;

public class RetrievePlayerOperation implements Operation {
    private final PlayerRepository players;

    public RetrievePlayerOperation(PlayerRepository players) {
        this.players = players;
    }

    @Override
    public Output execute(Input input) {
        String id = input.get("id");
        if (id == null) return Response.error(400, "Falta id");
        return players.findById(id)
                .<Output>map(p -> Response.ok(PlayerView.of(p)))
                .orElseGet(() -> Response.error(404, "Jugador no encontrado"));
    }
}
