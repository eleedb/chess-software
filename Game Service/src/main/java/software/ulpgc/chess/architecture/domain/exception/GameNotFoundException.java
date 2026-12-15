package software.ulpgc.chess.architecture.domain.exception;

public class GameNotFoundException extends RuntimeException {
    public GameNotFoundException() {
        super("Game not found.");
    }
}
