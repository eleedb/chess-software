package software.ulpgc.chess.architecture.domain.exception;

public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException() {
        super("Sesión no válida o caducada. Vuelve a iniciar sesión.");
    }
}
