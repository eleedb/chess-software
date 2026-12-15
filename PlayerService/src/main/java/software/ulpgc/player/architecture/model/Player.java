package software.ulpgc.player.architecture.model;

import java.time.Instant;

/** A user who has played at least one game. Never deleted, so that the history stays consistent. */
public record Player(String id, Instant registeredAt) {
}
