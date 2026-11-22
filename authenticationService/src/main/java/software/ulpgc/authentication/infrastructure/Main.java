package software.ulpgc.authentication.infrastructure;

import com.google.gson.Gson;
import io.javalin.Javalin;
import software.ulpgc.authentication.architecture.Operation;
import software.ulpgc.authentication.architecture.domain.service.PasswordPolicy;
import software.ulpgc.authentication.architecture.model.Credential;
import software.ulpgc.authentication.architecture.operations.*;
import software.ulpgc.authentication.architecture.ports.*;
import software.ulpgc.authentication.infrastructure.adapters.http.OperationHandler;
import software.ulpgc.authentication.infrastructure.adapters.json.GsonFactory;
import software.ulpgc.authentication.infrastructure.adapters.json.JsonFileStore;
import software.ulpgc.authentication.infrastructure.adapters.notification.ConsolePasswordResetNotifier;
import software.ulpgc.authentication.infrastructure.adapters.persistence.InMemoryPasswordResetTokenRepository;
import software.ulpgc.authentication.infrastructure.adapters.persistence.InMemorySessionRepository;
import software.ulpgc.authentication.infrastructure.adapters.persistence.JsonFileCredentialRepository;
import software.ulpgc.authentication.infrastructure.adapters.security.Pbkdf2PasswordHasher;
import software.ulpgc.authentication.infrastructure.adapters.security.SecureRandomTokenGenerator;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;

/**
 * AuthenticationService: login/logout, verificación de sesiones y recuperación de contraseña.
 * Las rutas /internal/** solo deben ser accesibles desde otros servicios (nginx no las publica).
 */
public class Main {
    public static void main(String[] args) {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "7072"));
        Path data = Path.of(System.getenv().getOrDefault("DATA_DIR", "data"));
        String resetPage = System.getenv().getOrDefault("RESET_PAGE_URL", "http://localhost/");

        Gson gson = GsonFactory.create();
        Clock clock = Clock.systemUTC();
        CredentialRepository credentials = new JsonFileCredentialRepository(
                new JsonFileStore<>(data.resolve("credentials.json"), Credential.class, gson));
        SessionRepository sessions = new InMemorySessionRepository();
        PasswordResetTokenRepository resetTokens = new InMemoryPasswordResetTokenRepository();
        PasswordHasher hasher = new Pbkdf2PasswordHasher();
        TokenGenerator tokens = new SecureRandomTokenGenerator();
        PasswordResetNotifier notifier = new ConsolePasswordResetNotifier(resetPage);
        PasswordPolicy policy = new PasswordPolicy();

        Operation registerCredentials = new RegisterCredentialsOperation(credentials, hasher, policy);
        Operation removeCredentials = new RemoveCredentialsOperation(credentials, sessions, resetTokens);
        Operation login = new LoginOperation(credentials, sessions, hasher, tokens, clock, Duration.ofHours(12));
        Operation logout = new LogoutOperation(sessions);
        Operation verify = new VerifySessionOperation(sessions, clock);
        Operation forgot = new RequestPasswordResetOperation(credentials, resetTokens, tokens, notifier,
                clock, Duration.ofMinutes(30));
        Operation reset = new ResetPasswordOperation(resetTokens, credentials, sessions, hasher, policy, clock);

        Javalin.create(config -> {
            config.routes.post("/api/auth/login", new OperationHandler(login, gson));
            config.routes.post("/api/auth/logout", new OperationHandler(logout, gson));
            config.routes.get("/api/auth/session", new OperationHandler(verify, gson));
            config.routes.post("/api/auth/password/forgot", new OperationHandler(forgot, gson));
            config.routes.post("/api/auth/password/reset", new OperationHandler(reset, gson));

            config.routes.post("/internal/credentials", new OperationHandler(registerCredentials, gson));
            config.routes.delete("/internal/credentials/{userId}", new OperationHandler(removeCredentials, gson));
        }).start(port);
    }
}
