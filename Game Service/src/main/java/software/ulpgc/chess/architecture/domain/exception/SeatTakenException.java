package software.ulpgc.chess.architecture.domain.exception;

/** The player is already connected to the game from another window. */
public class SeatTakenException extends RuntimeException {
    public SeatTakenException() {
        super("You are already connected to this game from another window.");
    }
}
