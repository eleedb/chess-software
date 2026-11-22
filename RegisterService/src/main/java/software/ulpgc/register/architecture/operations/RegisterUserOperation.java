package software.ulpgc.register.architecture.operations;

import software.ulpgc.register.architecture.Operation;
import software.ulpgc.register.architecture.Response;
import software.ulpgc.register.architecture.domain.exception.CredentialsRejectedException;
import software.ulpgc.register.architecture.domain.exception.InvalidAccountDataException;
import software.ulpgc.register.architecture.domain.exception.ServiceUnavailableException;
import software.ulpgc.register.architecture.domain.service.AccountDataValidator;
import software.ulpgc.register.architecture.model.User;
import software.ulpgc.register.architecture.ports.CredentialsGateway;
import software.ulpgc.register.architecture.ports.UserRepository;

import java.time.Clock;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Alta de una cuenta. Guarda el perfil y pide al AuthenticationService que guarde la contraseña;
 * si eso falla, deshace el alta (compensación) para no dejar cuentas sin credenciales.
 */
public class RegisterUserOperation implements Operation {
    private final UserRepository users;
    private final CredentialsGateway credentials;
    private final AccountDataValidator validator;
    private final Clock clock;

    public RegisterUserOperation(UserRepository users, CredentialsGateway credentials,
                                 AccountDataValidator validator, Clock clock) {
        this.users = users;
        this.credentials = credentials;
        this.validator = validator;
        this.clock = clock;
    }

    @Override
    public Output execute(Input input) {
        String username = trim(input.get("username"));
        String email = trim(input.get("email"));
        String password = input.get("password");
        if (password == null || password.isEmpty()) return Response.error(400, "Falta password");
        try {
            validator.check(username, email);
        } catch (InvalidAccountDataException e) {
            return Response.error(400, e.getMessage());
        }

        User user = new User(UUID.randomUUID().toString(), username, email.toLowerCase(Locale.ROOT), clock.instant());
        if (!users.add(user)) return Response.error(409, "El nombre de usuario o el email ya están registrados");

        try {
            credentials.register(user.id(), user.username(), user.email(), password);
        } catch (CredentialsRejectedException e) {
            users.remove(user.id());
            return Response.error(400, e.getMessage());
        } catch (ServiceUnavailableException e) {
            users.remove(user.id());
            return Response.error(503, "No se pudo completar el registro, inténtalo más tarde");
        }
        return Response.created(Map.of(
                "id", user.id(),
                "username", user.username(),
                "email", user.email(),
                "registeredAt", user.registeredAt().toString()));
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
