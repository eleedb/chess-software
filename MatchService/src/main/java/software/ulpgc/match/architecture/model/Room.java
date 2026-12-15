package software.ulpgc.match.architecture.model;

import java.security.SecureRandom;
import java.time.Instant;

/**
 * Waiting room. The host opens it and shares its code; when a guest joins, the Match starts
 * (the host plays White, the guest Black). It is immutable: each status change returns a new room.
 */
public record Room(String code, String hostPlayerId, String guestPlayerId,
                   RoomStatus status, String matchId, Instant createdAt) {
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; // without 0/O or 1/I, which are easily confused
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
