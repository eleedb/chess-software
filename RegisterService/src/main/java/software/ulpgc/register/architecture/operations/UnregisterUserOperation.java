package software.ulpgc.register.architecture.operations;

import software.ulpgc.register.architecture.Operation;
import software.ulpgc.register.architecture.Response;
import software.ulpgc.register.architecture.ports.CredentialsGateway;
import software.ulpgc.register.architecture.ports.SessionVerifier;
import software.ulpgc.register.architecture.ports.UserRepository;

import java.util.Optional;

/** Baja de la propia cuenta. El registro como jugador (PlayerService) se conserva a propósito. */
public class UnregisterUserOperation implements Operation {
    private final UserRepository users;
    private final CredentialsGateway credentials;
    private final SessionVerifier sessions;

    public UnregisterUserOperation(UserRepository users, CredentialsGateway credentials, SessionVerifier sessions) {
        this.users = users;
        this.credentials = credentials;
        this.sessions = sessions;
    }

    @Override
    public Output execute(Input input) {
        String id = input.get("id");
        Optional<String> requester = sessions.userIdOf(input.get(Input.SESSION_TOKEN));
        if (requester.isEmpty()) return Response.error(401, "Necesitas iniciar sesión");
        if (!requester.get().equals(id)) return Response.error(403, "Solo puedes dar de baja tu propia cuenta");

        credentials.remove(id);
        users.remove(id);
        return Response.noContent();
    }
}
