package software.ulpgc.frontend.architecture.model;

import java.time.Instant;

/** Una fila del histórico del usuario. */
public record PlayedGame(String gameId, String rival, Side side, Instant createdAt) {
}
