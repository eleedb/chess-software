package software.ulpgc.register.architecture.ports;

/** Puerto hacia el servicio que custodia las contraseñas (AuthenticationService). */
public interface CredentialsGateway {
    /**
     * @throws software.ulpgc.register.architecture.domain.exception.CredentialsRejectedException si no se aceptan
     * @throws software.ulpgc.register.architecture.domain.exception.ServiceUnavailableException si no responde
     */
    void register(String userId, String username, String email, String password);

    void remove(String userId);
}
