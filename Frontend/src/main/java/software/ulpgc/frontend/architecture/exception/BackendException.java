package software.ulpgc.frontend.architecture.exception;

/** El servidor ha rechazado la petición o no responde. El mensaje se puede enseñar al usuario. */
public class BackendException extends RuntimeException {
    public BackendException(String message) {
        super(message);
    }
}
