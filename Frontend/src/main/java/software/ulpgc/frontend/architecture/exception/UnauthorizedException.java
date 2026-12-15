package software.ulpgc.frontend.architecture.exception;

/** La sesión ha caducado, o el usuario y la contraseña no coinciden. */
public class UnauthorizedException extends BackendException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
