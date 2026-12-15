package software.ulpgc.authentication.architecture.operations;

import software.ulpgc.authentication.architecture.Operation;
import software.ulpgc.authentication.architecture.Response;
import software.ulpgc.authentication.architecture.model.Credential;
import software.ulpgc.authentication.architecture.model.Token;
import software.ulpgc.authentication.architecture.ports.CredentialRepository;
import software.ulpgc.authentication.architecture.ports.PasswordHasher;
import software.ulpgc.authentication.architecture.ports.TokenRepository;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

public class LoginOperation implements Operation {
    private static final Duration SESSION_DURATION = Duration.ofHours(12);

    private final CredentialRepository credentials;
    private final TokenRepository sessions;
    private final PasswordHasher hasher;

    public LoginOperation(CredentialRepository credentials, TokenRepository sessions, PasswordHasher hasher) {
        this.credentials = credentials;
        this.sessions = sessions;
        this.hasher = hasher;
    }

    @Override
    public Output execute(Input input) {
        String password = input.get("password");
        Optional<Credential> credential = credentials.findByLogin(input.get("username"))
                .filter(c -> hasher.matches(password, c.passwordHash()));
        // The same error whether the user does not exist or the password is wrong, so as not to reveal which accounts exist
        if (credential.isEmpty()) return Response.error(401, "Wrong username or password");

        Token session = Token.create(credential.get().userId(), SESSION_DURATION);
        sessions.save(session);
        return Response.ok(Map.of(
                "token", session.value(),
                "userId", session.userId(),
                "username", credential.get().username(),
                "expiresAt", session.expiresAt().toString()));
    }
}
