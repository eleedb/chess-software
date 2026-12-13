package software.ulpgc.match.infrastructure;

import com.google.gson.Gson;
import io.javalin.Javalin;
import software.ulpgc.match.architecture.Operation;
import software.ulpgc.match.architecture.model.Match;
import software.ulpgc.match.architecture.model.Room;
import software.ulpgc.match.architecture.operations.*;
import software.ulpgc.match.architecture.ports.MatchRepository;
import software.ulpgc.match.architecture.ports.RoomRepository;
import software.ulpgc.match.architecture.ports.SessionVerifier;
import software.ulpgc.match.infrastructure.adapters.gateways.HttpGameGateway;
import software.ulpgc.match.infrastructure.adapters.gateways.HttpPlayerGateway;
import software.ulpgc.match.infrastructure.adapters.gateways.HttpSessionVerifier;
import software.ulpgc.match.infrastructure.adapters.http.HttpJsonClient;
import software.ulpgc.match.infrastructure.adapters.http.OperationHandler;
import software.ulpgc.match.infrastructure.adapters.json.GsonFactory;
import software.ulpgc.match.infrastructure.adapters.persistence.JsonFileMatchRepository;
import software.ulpgc.match.infrastructure.adapters.persistence.JsonFileRoomRepository;
import software.ulpgc.match.infrastructure.adapters.persistence.JsonFileStore;

import java.nio.file.Path;

/** MatchService: salas de espera y relación entre dos jugadores y la partida que juegan. */
public class Main {
    public static void main(String[] args) {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "7074"));
        Path data = Path.of(System.getenv().getOrDefault("DATA_DIR", "data"));
        String playerUrl = System.getenv().getOrDefault("PLAYER_URL", "http://127.0.0.1:7073");
        String gameUrl = System.getenv().getOrDefault("GAME_URL", "http://127.0.0.1:7070");
        String authUrl = System.getenv().getOrDefault("AUTH_URL", "http://127.0.0.1:7072");

        Gson gson = GsonFactory.create();
        MatchRepository matches = new JsonFileMatchRepository(new JsonFileStore<>(data.resolve("matches.json"), Match.class, gson));
        RoomRepository rooms = new JsonFileRoomRepository(new JsonFileStore<>(data.resolve("rooms.json"), Room.class, gson));
        SessionVerifier sessions = new HttpSessionVerifier(new HttpJsonClient(authUrl, gson));

        Operation openRoom = new OpenRoomOperation(rooms, sessions);
        Operation retrieveRoom = new RetrieveRoomOperation(rooms);
        Operation joinRoom = new JoinRoomOperation(rooms, matches,
                new HttpPlayerGateway(new HttpJsonClient(playerUrl, gson)),
                new HttpGameGateway(new HttpJsonClient(gameUrl, gson)), sessions);
        Operation finishRoom = new FinishRoomOperation(rooms, sessions);
        Operation retrieveMatch = new RetrieveMatchOperation(matches);
        Operation listByPlayer = new ListPlayerMatchesOperation(matches);
        Operation findByGame = new FindMatchByGameOperation(matches);

        Javalin.create(config -> {
            config.routes.post("/api/matches/rooms", new OperationHandler(openRoom, gson));
            config.routes.get("/api/matches/rooms/{code}", new OperationHandler(retrieveRoom, gson));
            config.routes.post("/api/matches/rooms/{code}/join", new OperationHandler(joinRoom, gson));
            config.routes.post("/api/matches/rooms/{code}/finish", new OperationHandler(finishRoom, gson));
            config.routes.get("/api/matches", new OperationHandler(listByPlayer, gson));
            config.routes.get("/api/matches/{id}", new OperationHandler(retrieveMatch, gson));
            config.routes.get("/api/matches/by-game/{gameId}", new OperationHandler(findByGame, gson));
        }).start(port);
    }
}
