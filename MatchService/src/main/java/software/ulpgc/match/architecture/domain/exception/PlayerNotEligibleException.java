package software.ulpgc.match.architecture.domain.exception;

/** El id indicado no corresponde a ningún usuario, así que no puede jugar. */
public class PlayerNotEligibleException extends RuntimeException {
    public PlayerNotEligibleException(String playerId) {
        super("No existe ningún usuario con id " + playerId);
    }
}
