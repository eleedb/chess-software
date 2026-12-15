package software.ulpgc.chess.architecture.domain.exception;

public class GameInPlayException extends RuntimeException {
    public GameInPlayException() {
        super("La partida se está jugando en vivo; mueve desde el tablero.");
    }
}
