package software.ulpgc.frontend.architecture.exception;

/** The server has rejected the request or does not respond. The message can be shown to the user. */
public class BackendException extends RuntimeException {
    public BackendException(String message) {
        super(message);
    }
}
