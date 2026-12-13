package software.ulpgc.register.architecture.operations;

import software.ulpgc.register.architecture.Operation;
import software.ulpgc.register.architecture.Response;
import software.ulpgc.register.architecture.domain.exception.CredentialsRejectedException;
import software.ulpgc.register.architecture.domain.exception.ServiceUnavailableException;
import software.ulpgc.register.architecture.model.User;
import software.ulpgc.register.architecture.ports.CredentialsGateway;
import software.ulpgc.register.architecture.ports.UserRepository;

import java.time.Instant;
import java.util.UUID;

/**
 * Alta de una cuenta: guarda el perfil y pide a AuthenticationService que guarde la contraseña.
 * Si eso falla, deshace el alta para no dejar cuentas sin contraseña.
 */
public class RegisterUserOperation implements Operation {
    private final UserRepository users;
    private final CredentialsGateway credentials;

    public RegisterUserOperation(UserRepository users, CredentialsGateway credentials) {
        this.users = users;
        this.credentials = credentials;
    }

    @Override
    public Output execute(Input input) {
        String username = input.get("username"), email = input.get("email"), password = input.get("password");
        if (!User.isValidUsername(username))
            return Response.error(400, "El nombre de usuario debe tener 3-20 letras, números o '_'");
        if (!User.isValidEmail(email)) return Response.error(400, "Email no válido");

        User user = new User(UUID.randomUUID().toString(), username, email.toLowerCase(), Instant.now());
        if (!users.add(user)) return Response.error(409, "El nombre de usuario o el email ya están registrados");

        try {
            credentials.register(user.id(), user.username(), user.email(), password);
        } catch (CredentialsRejectedException e) {
            users.remove(user.id());
            return Response.error(400, e.getMessage());
        } catch (ServiceUnavailableException e) {
            users.remove(user.id());
            throw e;
        }
        return Response.created(user);
    }
}
