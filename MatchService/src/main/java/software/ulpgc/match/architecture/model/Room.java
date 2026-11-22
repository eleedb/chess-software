package software.ulpgc.match.architecture.model;

import software.ulpgc.match.architecture.domain.exception.InvalidMatchException;
import software.ulpgc.match.architecture.domain.exception.RoomFullException;

import java.time.Instant;

/**
 * Sala de espera: un anfitrión la abre y comparte su código (ej: "A7X2"); cuando un invitado se une
 * se crea el {@link Match} entre ambos. El anfitrión juega con blancas y el invitado con negras.
 * La partida en sí (tablero, jugadas) vive en GameService; aquí solo guardamos el id del Match.
 * Es inmutable: cada transición devuelve una sala nueva.
 */
public record Room(String code, String hostPlayerId, String guestPlayerId,
                   RoomStatus status, String matchId, Instant createdAt) {

    public static Room open(String code, String hostPlayerId, Instant now) {
        if (hostPlayerId == null || hostPlayerId.isBlank())
            throw new InvalidMatchException("Falta el anfitrión de la sala");
        return new Room(code, hostPlayerId, null, RoomStatus.WAITING, null, now);
    }

    /** Comprueba, sin cambiar nada, que el invitado puede unirse. */
    public void checkCanBeJoinedBy(String guestPlayerId) {
        if (status != RoomStatus.WAITING)
            throw new RoomFullException("La sala " + code + " ya está llena o ha finalizado.");
        Match.checkPlayers(hostPlayerId, guestPlayerId);
    }

    /** Un segundo jugador se une a la sala y empieza la partida {@code matchId}. */
    public Room joinPlayer(String guestPlayerId, String matchId) {
        checkCanBeJoinedBy(guestPlayerId);
        return new Room(code, hostPlayerId, guestPlayerId, RoomStatus.PLAYING, matchId, createdAt);
    }

    public Room finishGame() {
        return new Room(code, hostPlayerId, guestPlayerId, RoomStatus.FINISHED, matchId, createdAt);
    }

    public boolean hasPlayer(String playerId) {
        return hostPlayerId.equals(playerId) || (guestPlayerId != null && guestPlayerId.equals(playerId));
    }
}
