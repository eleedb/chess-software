package software.ulpgc.register.architecture.ports;

/** Port to AuthenticationService, which stores the passwords. */
public interface CredentialsGateway {
    void register(String userId, String username, String email, String password);

    void remove(String userId);
}
