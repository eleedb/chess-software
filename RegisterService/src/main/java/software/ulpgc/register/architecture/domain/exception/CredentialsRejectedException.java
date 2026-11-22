package software.ulpgc.register.architecture.domain.exception;

/** El servicio de autenticación no acepta la contraseña (p. ej. demasiado débil). */
public class CredentialsRejectedException extends RuntimeException {
    public CredentialsRejectedException(String message) {
        super(message);
    }
}
