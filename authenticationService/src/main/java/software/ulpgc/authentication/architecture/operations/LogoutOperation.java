package software.ulpgc.authentication.architecture.operations;

import software.ulpgc.authentication.architecture.Operation;
import software.ulpgc.authentication.architecture.Response;
import software.ulpgc.authentication.architecture.ports.TokenRepository;

public class LogoutOperation implements Operation {
    private final TokenRepository sessions;

    public LogoutOperation(TokenRepository sessions) {
        this.sessions = sessions;
    }

    @Override
    public Output execute(Input input) {
        sessions.remove(input.get(Input.SESSION_TOKEN));
        return Response.noContent();
    }
}
