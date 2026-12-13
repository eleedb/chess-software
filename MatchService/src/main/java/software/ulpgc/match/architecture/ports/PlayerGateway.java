package software.ulpgc.match.architecture.ports;

/** Puerto hacia PlayerService. */
public interface PlayerGateway {
    /** Registra al usuario como jugador (si ya lo era, no hace nada). */
    void ensurePlayer(String userId);
}
