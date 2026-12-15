package software.ulpgc.frontend.architecture.model;

/** A game between two players. {@code createdAt} is an ISO-8601 date. */
public record Match(String id, String whitePlayerId, String blackPlayerId, String gameId, String createdAt) {
    public Side sideOf(String userId) {
        return whitePlayerId.equals(userId) ? Side.WHITE : Side.BLACK;
    }

    public String rivalOf(String userId) {
        return whitePlayerId.equals(userId) ? blackPlayerId : whitePlayerId;
    }
}
