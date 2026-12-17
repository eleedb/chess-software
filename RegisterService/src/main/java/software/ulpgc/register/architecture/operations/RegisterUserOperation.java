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
 * Creates an account: saves the profile and asks AuthenticationService to store the password.
 * If that fails, it undoes the registration so that no account is left without a password.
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
            return Response.error(400, "The username must have 3-20 letters, numbers or '_'");
        if (!User.isValidEmail(email)) return Response.error(400, "Invalid email");

        User user = new User(UUID.randomUUID().toString(), username, email.toLowerCase(), Instant.now());
        if (!users.add(user)) return Response.error(409, "The username or email is already registered");

        return registerCredentials(user, password);
    }

    /** Asks AuthenticationService to store the password; if it fails, the user is removed so that no account is left without one. */
    private Output registerCredentials(User user, String password) {
        try {
            credentials.register(user.id(), user.username(), user.email(), password);
            return Response.created(user);
        } catch (CredentialsRejectedException e) {
            users.remove(user.id());
            return Response.error(400, e.getMessage());
        } catch (ServiceUnavailableException e) {
            users.remove(user.id());
            throw e;
        }
    }
}
