package software.ulpgc.match.architecture.ports;

/** Port to PlayerService. */
public interface PlayerGateway {
    /** Registers the user as a player (does nothing if they already were one). */
    void ensurePlayer(String userId);
}
