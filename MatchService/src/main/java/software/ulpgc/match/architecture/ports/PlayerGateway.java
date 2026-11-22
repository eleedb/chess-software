package software.ulpgc.match.architecture.ports;

/** Puerto hacia PlayerService. */
public interface PlayerGateway {
    /**
     * Garantiza que el usuario queda registrado como jugador (idempotente).
     * @throws software.ulpgc.match.architecture.domain.exception.PlayerNotEligibleException si el usuario no existe
     */
    void ensurePlayer(String userId);
}
