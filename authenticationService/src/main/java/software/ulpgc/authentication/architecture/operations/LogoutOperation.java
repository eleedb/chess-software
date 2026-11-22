package software.ulpgc.authentication.architecture.operations;

import software.ulpgc.authentication.architecture.Operation;
import software.ulpgc.authentication.architecture.Response;
import software.ulpgc.authentication.architecture.ports.SessionRepository;

public class LogoutOperation implements Operation {
    private final SessionRepository sessions;

    public LogoutOperation(SessionRepository sessions) {
        this.sessions = sessions;
    }

    @Override
    public Output execute(Input input) {
        String token = input.get(Input.SESSION_TOKEN);
        if (token == null) return Response.error(401, "Falta el token de sesión");
        sessions.remove(token);
        return Response.noContent();
    }
}
