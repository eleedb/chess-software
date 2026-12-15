package software.ulpgc.frontend.architecture.model;

/** Una partida entre dos jugadores. {@code createdAt} es una fecha ISO-8601. */
public record Match(String id, String whitePlayerId, String blackPlayerId, String gameId, String createdAt) {
    public Side sideOf(String userId) {
        return whitePlayerId.equals(userId) ? Side.WHITE : Side.BLACK;
    }

    public String rivalOf(String userId) {
        return whitePlayerId.equals(userId) ? blackPlayerId : whitePlayerId;
    }
}
