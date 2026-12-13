package software.ulpgc.match.architecture.model;

import java.time.Instant;

/** Quién juega con cada color en una partida de GameService. Las jugadas no se guardan aquí. */
public record Match(String id, String whitePlayerId, String blackPlayerId, String gameId, Instant createdAt) {

    public boolean involves(String playerId) {
        return whitePlayerId.equals(playerId) || blackPlayerId.equals(playerId);
    }
}
