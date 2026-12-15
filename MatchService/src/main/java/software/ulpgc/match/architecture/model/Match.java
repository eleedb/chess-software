package software.ulpgc.match.architecture.model;

import java.time.Instant;

/** Who plays each color in a GameService game. The moves are not stored here. */
public record Match(String id, String whitePlayerId, String blackPlayerId, String gameId, Instant createdAt) {

    public boolean involves(String playerId) {
        return whitePlayerId.equals(playerId) || blackPlayerId.equals(playerId);
    }
}
