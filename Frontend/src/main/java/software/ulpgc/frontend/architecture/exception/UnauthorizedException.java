package software.ulpgc.frontend.architecture.exception;

/** The session has expired, or the username and password do not match. */
public class UnauthorizedException extends BackendException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
