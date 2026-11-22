package software.ulpgc.match.infrastructure;

import com.google.gson.Gson;
import io.javalin.Javalin;
import software.ulpgc.match.architecture.Operation;
import software.ulpgc.match.architecture.domain.service.MatchMaker;
import software.ulpgc.match.architecture.model.Match;
import software.ulpgc.match.architecture.model.Room;
import software.ulpgc.match.architecture.operations.*;
import software.ulpgc.match.architecture.ports.GameGateway;
import software.ulpgc.match.architecture.ports.MatchRepository;
import software.ulpgc.match.architecture.ports.PlayerGateway;
import software.ulpgc.match.architecture.ports.RoomRepository;
import software.ulpgc.match.architecture.ports.SessionVerifier;
import software.ulpgc.match.infrastructure.adapters.gateways.HttpSessionVerifier;
import software.ulpgc.match.infrastructure.adapters.RandomRoomCodeGenerator;
import software.ulpgc.match.infrastructure.adapters.persistence.JsonFileRoomRepository;
import software.ulpgc.match.infrastructure.adapters.gateways.HttpGameGateway;
import software.ulpgc.match.infrastructure.adapters.gateways.HttpPlayerGateway;
import software.ulpgc.match.infrastructure.adapters.http.HttpJsonClient;
import software.ulpgc.match.infrastructure.adapters.http.OperationHandler;
import software.ulpgc.match.infrastructure.adapters.json.GsonFactory;
import software.ulpgc.match.infrastructure.adapters.json.JsonFileStore;
import software.ulpgc.match.infrastructure.adapters.persistence.JsonFileMatchRepository;

import java.nio.file.Path;
import java.time.Clock;

/** MatchService: relación entre dos jugadores y la partida que juegan. */
public class Main {
    public static void main(String[] args) {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "7074"));
        Path data = Path.of(System.getenv().getOrDefault("DATA_DIR", "data"));
        String playerUrl = System.getenv().getOrDefault("PLAYER_URL", "http://127.0.0.1:7073");
        String gameUrl = System.getenv().getOrDefault("GAME_URL", "http://127.0.0.1:7070");
        String authUrl = System.getenv().getOrDefault("AUTH_URL", "http://127.0.0.1:7072");

        Gson gson = GsonFactory.create();
        SessionVerifier sessions = new HttpSessionVerifier(new HttpJsonClient(authUrl, gson));
        MatchRepository matches = new JsonFileMatchRepository(
                new JsonFileStore<>(data.resolve("matches.json"), Match.class, gson));
        PlayerGateway players = new HttpPlayerGateway(new HttpJsonClient(playerUrl, gson));
        GameGateway games = new HttpGameGateway(new HttpJsonClient(gameUrl, gson));

        RoomRepository rooms = new JsonFileRoomRepository(
                new JsonFileStore<>(data.resolve("rooms.json"), Room.class, gson));
        Clock clock = Clock.systemUTC();
        MatchMaker matchMaker = new MatchMaker(matches, players, games, clock);

        Operation create = new CreateMatchOperation(matchMaker);
        Operation retrieve = new RetrieveMatchOperation(matches);
        Operation listByPlayer = new ListPlayerMatchesOperation(matches);
        Operation findByGame = new FindMatchByGameOperation(matches);
        Operation openRoom = new OpenRoomOperation(rooms, new RandomRoomCodeGenerator(), sessions, clock);
        Operation retrieveRoom = new RetrieveRoomOperation(rooms);
        Operation joinRoom = new JoinRoomOperation(rooms, matchMaker, sessions);
        Operation finishRoom = new FinishRoomOperation(rooms, sessions);

        Javalin.create(config -> {
            config.routes.post("/api/matches", new OperationHandler(create, gson));
            config.routes.get("/api/matches", new OperationHandler(listByPlayer, gson));
            config.routes.get("/api/matches/{id}", new OperationHandler(retrieve, gson));
            config.routes.get("/api/matches/by-game/{gameId}", new OperationHandler(findByGame, gson));

            // Salas de espera (requieren sesión): el anfitrión abre una sala, comparte el código y el invitado se une
            config.routes.post("/api/matches/rooms", new OperationHandler(openRoom, gson));
            config.routes.get("/api/matches/rooms/{code}", new OperationHandler(retrieveRoom, gson));
            config.routes.post("/api/matches/rooms/{code}/join", new OperationHandler(joinRoom, gson));
            config.routes.post("/api/matches/rooms/{code}/finish", new OperationHandler(finishRoom, gson));
        }).start(port);
    }
}
