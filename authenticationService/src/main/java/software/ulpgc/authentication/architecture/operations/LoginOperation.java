package software.ulpgc.authentication.architecture.operations;

import software.ulpgc.authentication.architecture.Operation;
import software.ulpgc.authentication.architecture.Response;
import software.ulpgc.authentication.architecture.model.Credential;
import software.ulpgc.authentication.architecture.model.Session;
import software.ulpgc.authentication.architecture.ports.CredentialRepository;
import software.ulpgc.authentication.architecture.ports.PasswordHasher;
import software.ulpgc.authentication.architecture.ports.SessionRepository;
import software.ulpgc.authentication.architecture.ports.TokenGenerator;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;

/** Login con nombre de usuario (o email) y contraseña. Devuelve un token de sesión. */
public class LoginOperation implements Operation {
    private static final String INVALID = "Usuario o contraseña incorrectos";

    private final CredentialRepository credentials;
    private final SessionRepository sessions;
    private final PasswordHasher hasher;
    private final TokenGenerator tokens;
    private final Clock clock;
    private final Duration sessionDuration;

    public LoginOperation(CredentialRepository credentials, SessionRepository sessions, PasswordHasher hasher,
                          TokenGenerator tokens, Clock clock, Duration sessionDuration) {
        this.credentials = credentials;
        this.sessions = sessions;
        this.hasher = hasher;
        this.tokens = tokens;
        this.clock = clock;
        this.sessionDuration = sessionDuration;
    }

    @Override
    public Output execute(Input input) {
        String login = input.get("username"), password = input.get("password");
        if (login == null || password == null) return Response.error(400, "Faltan username o password");

        Optional<Credential> credential = credentials.findByLogin(login);
        // Mismo mensaje si el usuario no existe o la contraseña falla: no revelamos qué cuentas existen.
        if (credential.isEmpty() || !hasher.matches(password, credential.get().passwordHash()))
            return Response.error(401, INVALID);

        Session session = new Session(tokens.generate(), credential.get().userId(), clock.instant().plus(sessionDuration));
        sessions.save(session);
        return Response.ok(Map.of(
                "token", session.token(),
                "userId", session.userId(),
                "username", credential.get().username(),
                "expiresAt", session.expiresAt().toString()));
    }
}
