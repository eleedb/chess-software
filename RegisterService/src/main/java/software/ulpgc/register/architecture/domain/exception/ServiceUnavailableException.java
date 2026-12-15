package software.ulpgc.register.architecture.domain.exception;

/** Another service we depend on does not respond or responds with an error. */
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String service) {
        super("Service unavailable: " + service);
    }
}
