package software.ulpgc.chess.architecture.domain.exception;

public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException() {
        super("Invalid or expired session. Please log in again.");
    }
}
