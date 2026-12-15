package software.ulpgc.frontend.architecture.model;

import java.time.Instant;

/** A row of the user's history. */
public record PlayedGame(String gameId, String rival, Side side, Instant createdAt) {
}
