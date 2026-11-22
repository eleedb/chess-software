package software.ulpgc.register.architecture.operations;

import software.ulpgc.register.architecture.Operation;
import software.ulpgc.register.architecture.Response;
import software.ulpgc.register.architecture.domain.exception.ServiceUnavailableException;
import software.ulpgc.register.architecture.ports.CredentialsGateway;
import software.ulpgc.register.architecture.ports.SessionVerifier;
import software.ulpgc.register.architecture.ports.UserRepository;

import java.util.Optional;

/**
 * Baja de una cuenta. Solo la puede pedir el propio usuario con su sesión.
 * Se borran cuenta y credenciales; el registro como jugador (PlayerService) se conserva a propósito.
 */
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
        String token = input.get(Input.SESSION_TOKEN);
        if (id == null) return Response.error(400, "Falta id");
        if (token == null) return Response.error(401, "Necesitas iniciar sesión");

        try {
            Optional<String> requester = sessions.userIdOf(token);
            if (requester.isEmpty()) return Response.error(401, "Sesión no válida o caducada");
            if (!requester.get().equals(id)) return Response.error(403, "Solo puedes dar de baja tu propia cuenta");
            if (users.findById(id).isEmpty()) return Response.error(404, "Usuario no encontrado");

            credentials.remove(id); // primero las credenciales: si falla, la cuenta sigue intacta
        } catch (ServiceUnavailableException e) {
            return Response.error(503, "No se pudo completar la baja, inténtalo más tarde");
        }
        users.remove(id);
        return Response.noContent();
    }
}
