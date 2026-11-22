package software.ulpgc.match.architecture.model;

import software.ulpgc.match.architecture.domain.exception.InvalidMatchException;

import java.time.Instant;

/**
 * Relación entre dos jugadores y la partida (GameService) que juegan.
 * El estado de la partida (jugadas, jaque mate...) no se duplica aquí: vive en GameService.
 */
public record Match(String id, String whitePlayerId, String blackPlayerId, String gameId, Instant createdAt) {

    public Match {
        checkPlayers(whitePlayerId, blackPlayerId);
    }

    /** Regla de dominio: dos jugadores, y distintos. */
    public static void checkPlayers(String whitePlayerId, String blackPlayerId) {
        if (whitePlayerId == null || blackPlayerId == null || whitePlayerId.isBlank() || blackPlayerId.isBlank())
            throw new InvalidMatchException("Una partida necesita dos jugadores");
        if (whitePlayerId.equals(blackPlayerId))
            throw new InvalidMatchException("Un jugador no puede jugar contra sí mismo");
    }

    public boolean involves(String playerId) {
        return whitePlayerId.equals(playerId) || blackPlayerId.equals(playerId);
    }
}
