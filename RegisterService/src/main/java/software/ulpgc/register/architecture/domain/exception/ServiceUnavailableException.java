package software.ulpgc.register.architecture.domain.exception;

/** Un servicio del que dependemos no responde o responde de forma inesperada. */
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String service) {
        super("Servicio no disponible: " + service);
    }

    public ServiceUnavailableException(String service, Throwable cause) {
        super("Servicio no disponible: " + service, cause);
    }
}
