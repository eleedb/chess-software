package software.ulpgc.match.architecture.domain.exception;

public class InvalidMatchException extends RuntimeException {
    public InvalidMatchException(String message) {
        super(message);
    }
}
