package software.ulpgc.register.architecture.domain.exception;

/** AuthenticationService no acepta la contraseña (por ejemplo, porque es demasiado débil). */
public class CredentialsRejectedException extends RuntimeException {
    public CredentialsRejectedException(String message) {
        super(message);
    }
}
