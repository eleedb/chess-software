package software.ulpgc.register.infrastructure;

import com.google.gson.Gson;
import io.javalin.Javalin;
import software.ulpgc.register.architecture.Operation;
import software.ulpgc.register.architecture.domain.service.AccountDataValidator;
import software.ulpgc.register.architecture.model.User;
import software.ulpgc.register.architecture.operations.RegisterUserOperation;
import software.ulpgc.register.architecture.operations.RetrieveUserOperation;
import software.ulpgc.register.architecture.operations.UnregisterUserOperation;
import software.ulpgc.register.architecture.ports.CredentialsGateway;
import software.ulpgc.register.architecture.ports.SessionVerifier;
import software.ulpgc.register.architecture.ports.UserRepository;
import software.ulpgc.register.infrastructure.adapters.gateways.HttpCredentialsGateway;
import software.ulpgc.register.infrastructure.adapters.gateways.HttpSessionVerifier;
import software.ulpgc.register.infrastructure.adapters.http.HttpJsonClient;
import software.ulpgc.register.infrastructure.adapters.http.OperationHandler;
import software.ulpgc.register.infrastructure.adapters.json.GsonFactory;
import software.ulpgc.register.infrastructure.adapters.json.JsonFileStore;
import software.ulpgc.register.infrastructure.adapters.persistence.JsonFileUserRepository;

import java.nio.file.Path;
import java.time.Clock;

/** RegisterService: alta y baja de cuentas de usuario. */
public class Main {
    public static void main(String[] args) {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "7071"));
        Path data = Path.of(System.getenv().getOrDefault("DATA_DIR", "data"));
        String authUrl = System.getenv().getOrDefault("AUTH_URL", "http://127.0.0.1:7072");

        Gson gson = GsonFactory.create();
        HttpJsonClient auth = new HttpJsonClient(authUrl, gson);
        UserRepository users = new JsonFileUserRepository(
                new JsonFileStore<>(data.resolve("users.json"), User.class, gson));
        CredentialsGateway credentials = new HttpCredentialsGateway(auth);
        SessionVerifier sessions = new HttpSessionVerifier(auth);

        Operation register = new RegisterUserOperation(users, credentials, new AccountDataValidator(), Clock.systemUTC());
        Operation retrieve = new RetrieveUserOperation(users);
        Operation unregister = new UnregisterUserOperation(users, credentials, sessions);

        Javalin.create(config -> {
            config.routes.post("/api/users", new OperationHandler(register, gson));
            config.routes.get("/api/users/{id}", new OperationHandler(retrieve, gson));
            config.routes.delete("/api/users/{id}", new OperationHandler(unregister, gson));
        }).start(port);
    }
}
