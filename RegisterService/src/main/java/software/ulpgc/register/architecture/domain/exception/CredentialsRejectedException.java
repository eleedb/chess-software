package software.ulpgc.register.architecture.domain.exception;

/** AuthenticationService does not accept the password (for example, because it is too weak). */
public class CredentialsRejectedException extends RuntimeException {
    public CredentialsRejectedException(String message) {
        super(message);
    }
}
