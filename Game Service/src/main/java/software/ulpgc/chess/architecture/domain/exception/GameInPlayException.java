package software.ulpgc.chess.architecture.domain.exception;

public class GameInPlayException extends RuntimeException {
    public GameInPlayException() {
        super("The game is being played live; move from the board.");
    }
}
