package software.ulpgc.player.architecture.operations;

import software.ulpgc.player.architecture.Operation;
import software.ulpgc.player.architecture.Response;
import software.ulpgc.player.architecture.ports.PlayerRepository;

public class ListPlayersOperation implements Operation {
    private final PlayerRepository players;

    public ListPlayersOperation(PlayerRepository players) {
        this.players = players;
    }

    @Override
    public Output execute(Input input) {
        return Response.ok(players.findAll().stream().map(PlayerView::of).toList());
    }
}
