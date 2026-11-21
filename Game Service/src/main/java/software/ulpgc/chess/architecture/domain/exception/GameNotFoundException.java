package software.ulpgc.chess.architecture.domain.exception;

public class GameNotFoundException extends RuntimeException {
    public GameNotFoundException(String id) {
        super("Game not found: " + id);
    }
}
