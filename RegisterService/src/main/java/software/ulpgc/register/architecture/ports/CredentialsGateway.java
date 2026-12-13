package software.ulpgc.register.architecture.ports;

/** Puerto hacia AuthenticationService, que es quien guarda las contraseñas. */
public interface CredentialsGateway {
    void register(String userId, String username, String email, String password);

    void remove(String userId);
}
