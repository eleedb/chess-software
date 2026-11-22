package software.ulpgc.player.architecture.model;

import java.time.Instant;

/**
 * Un usuario que ha jugado al menos una partida. Su id es el id del usuario.
 * Nunca se borra, aunque el usuario se dé de baja: así el historial de partidas sigue siendo coherente.
 */
public record Player(String id, Instant registeredAt) {
}
