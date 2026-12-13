package software.ulpgc.match.architecture.model;

import java.security.SecureRandom;
import java.time.Instant;

/**
 * Sala de espera. El anfitrión la abre y comparte su código; cuando un invitado se une empieza el Match
 * (anfitrión con blancas, invitado con negras). Es inmutable: cada cambio de estado devuelve una sala nueva.
 */
public record Room(String code, String hostPlayerId, String guestPlayerId,
                   RoomStatus status, String matchId, Instant createdAt) {
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; // sin 0/O ni 1/I, que se confunden
    private static final SecureRandom RANDOM = new SecureRandom();

    public static Room open(String hostPlayerId) {
        return new Room(randomCode(), hostPlayerId, null, RoomStatus.WAITING, null, Instant.now());
    }

    public boolean isWaiting() {
        return status == RoomStatus.WAITING;
    }

    public boolean hasPlayer(String playerId) {
        return hostPlayerId.equals(playerId) || playerId.equals(guestPlayerId);
    }

    public Room join(String guestPlayerId, String matchId) {
        return new Room(code, hostPlayerId, guestPlayerId, RoomStatus.PLAYING, matchId, createdAt);
    }

    public Room finish() {
        return new Room(code, hostPlayerId, guestPlayerId, RoomStatus.FINISHED, matchId, createdAt);
    }

    private static String randomCode() {
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 4; i++) code.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
        return code.toString();
    }
}
