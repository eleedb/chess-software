package software.ulpgc.player.architecture.operations;

import software.ulpgc.player.architecture.model.Player;

import java.util.Map;

/** Representación de un jugador en las respuestas. */
final class PlayerView {
    private PlayerView() {}

    static Map<String, String> of(Player player) {
        return Map.of("id", player.id(), "registeredAt", player.registeredAt().toString());
    }
}
