package software.ulpgc.chess.architecture.domain.exception;

/** El jugador ya está conectado a la partida desde otra ventana. */
public class SeatTakenException extends RuntimeException {
    public SeatTakenException() {
        super("Ya estás conectado a esta partida desde otra ventana.");
    }
}
