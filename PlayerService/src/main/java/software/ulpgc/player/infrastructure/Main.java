package software.ulpgc.player.infrastructure;

import com.google.gson.Gson;
import io.javalin.Javalin;
import software.ulpgc.player.architecture.Operation;
import software.ulpgc.player.architecture.model.Player;
import software.ulpgc.player.architecture.operations.ListPlayersOperation;
import software.ulpgc.player.architecture.operations.RegisterPlayerOperation;
import software.ulpgc.player.architecture.operations.RetrievePlayerOperation;
import software.ulpgc.player.architecture.ports.PlayerRepository;
import software.ulpgc.player.architecture.ports.UserDirectory;
import software.ulpgc.player.infrastructure.adapters.gateways.HttpUserDirectory;
import software.ulpgc.player.infrastructure.adapters.http.HttpJsonClient;
import software.ulpgc.player.infrastructure.adapters.http.OperationHandler;
import software.ulpgc.player.infrastructure.adapters.json.GsonFactory;
import software.ulpgc.player.infrastructure.adapters.json.JsonFileStore;
import software.ulpgc.player.infrastructure.adapters.persistence.JsonFilePlayerRepository;

import java.nio.file.Path;
import java.time.Clock;

/** PlayerService: registro permanente de los usuarios que han jugado alguna partida. */
public class Main {
    public static void main(String[] args) {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "7073"));
        Path data = Path.of(System.getenv().getOrDefault("DATA_DIR", "data"));
        String registerUrl = System.getenv().getOrDefault("REGISTER_URL", "http://127.0.0.1:7071");

        Gson gson = GsonFactory.create();
        PlayerRepository players = new JsonFilePlayerRepository(
                new JsonFileStore<>(data.resolve("players.json"), Player.class, gson));
        UserDirectory users = new HttpUserDirectory(new HttpJsonClient(registerUrl, gson));

        Operation register = new RegisterPlayerOperation(players, users, Clock.systemUTC());
        Operation retrieve = new RetrievePlayerOperation(players);
        Operation list = new ListPlayersOperation(players);

        Javalin.create(config -> {
            config.routes.get("/api/players", new OperationHandler(list, gson));
            config.routes.get("/api/players/{id}", new OperationHandler(retrieve, gson));
            config.routes.put("/api/players/{id}", new OperationHandler(register, gson));
        }).start(port);
    }
}
