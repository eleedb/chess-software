package software.ulpgc.register.architecture.domain.exception;

/** Otro servicio del que dependemos no responde o responde con un error. */
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String service) {
        super("Servicio no disponible: " + service);
    }
}
