package software.ulpgc.authentication.architecture.operations;

import software.ulpgc.authentication.architecture.Operation;
import software.ulpgc.authentication.architecture.Response;
import software.ulpgc.authentication.architecture.model.Token;
import software.ulpgc.authentication.architecture.ports.TokenRepository;

import java.util.Map;
import java.util.Optional;

/** Tells which user a session token belongs to. Used by the web and the other services. */
public class VerifySessionOperation implements Operation {
    private final TokenRepository sessions;

    public VerifySessionOperation(TokenRepository sessions) {
        this.sessions = sessions;
    }

    @Override
    public Output execute(Input input) {
        Optional<Token> session = sessions.find(input.get(Input.SESSION_TOKEN)).filter(s -> !s.isExpired());
        if (session.isEmpty()) return Response.error(401, "Invalid or expired session");
        return Response.ok(Map.of(
                "userId", session.get().userId(),
                "expiresAt", session.get().expiresAt().toString()));
    }
}
