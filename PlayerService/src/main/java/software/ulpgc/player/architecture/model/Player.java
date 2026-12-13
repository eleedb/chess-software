package software.ulpgc.player.architecture.model;

import java.time.Instant;

/** Usuario que ha jugado al menos una partida. Nunca se borra, para que el historial siga siendo coherente. */
public record Player(String id, Instant registeredAt) {
}
