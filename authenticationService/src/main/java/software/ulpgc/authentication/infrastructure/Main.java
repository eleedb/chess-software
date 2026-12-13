package software.ulpgc.authentication.infrastructure;

import com.google.gson.Gson;
import io.javalin.Javalin;
import software.ulpgc.authentication.architecture.Operation;
import software.ulpgc.authentication.architecture.model.Credential;
import software.ulpgc.authentication.architecture.operations.*;
import software.ulpgc.authentication.architecture.ports.CredentialRepository;
import software.ulpgc.authentication.architecture.ports.PasswordHasher;
import software.ulpgc.authentication.architecture.ports.TokenRepository;
import software.ulpgc.authentication.infrastructure.adapters.http.OperationHandler;
import software.ulpgc.authentication.infrastructure.adapters.notification.ConsolePasswordResetNotifier;
import software.ulpgc.authentication.infrastructure.adapters.persistence.InMemoryTokenRepository;
import software.ulpgc.authentication.infrastructure.adapters.persistence.JsonFileCredentialRepository;
import software.ulpgc.authentication.infrastructure.adapters.persistence.JsonFileStore;
import software.ulpgc.authentication.infrastructure.adapters.security.Pbkdf2PasswordHasher;

import java.nio.file.Path;

/** AuthenticationService. Las rutas /internal/** solo las usan otros servicios: nginx no las publica. */
public class Main {
    public static void main(String[] args) {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "7072"));
        Path data = Path.of(System.getenv().getOrDefault("DATA_DIR", "data"));
        String resetPage = System.getenv().getOrDefault("RESET_PAGE_URL", "http://localhost/");

        Gson gson = new Gson();
        CredentialRepository credentials = new JsonFileCredentialRepository(
                new JsonFileStore<>(data.resolve("credentials.json"), Credential.class, gson));
        TokenRepository sessions = new InMemoryTokenRepository();
        TokenRepository resetTokens = new InMemoryTokenRepository();
        PasswordHasher hasher = new Pbkdf2PasswordHasher();

        Operation login = new LoginOperation(credentials, sessions, hasher);
        Operation logout = new LogoutOperation(sessions);
        Operation verify = new VerifySessionOperation(sessions);
        Operation forgot = new RequestPasswordResetOperation(credentials, resetTokens,
                new ConsolePasswordResetNotifier(resetPage));
        Operation reset = new ResetPasswordOperation(resetTokens, sessions, credentials, hasher);
        Operation registerCredentials = new RegisterCredentialsOperation(credentials, hasher);
        Operation removeCredentials = new RemoveCredentialsOperation(credentials, sessions, resetTokens);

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
