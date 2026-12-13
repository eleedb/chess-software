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
        return players.findById(input.get("id"))
                .<Output>map(Response::ok)
                .orElse(Response.error(404, "Jugador no encontrado"));
    }
}
