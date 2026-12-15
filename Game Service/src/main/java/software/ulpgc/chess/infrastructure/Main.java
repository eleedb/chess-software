package software.ulpgc.chess.infrastructure;

import com.google.gson.Gson;
import io.javalin.Javalin;
import software.ulpgc.chess.architecture.application.LiveGameService;
import software.ulpgc.chess.architecture.operations.AddMoveOperation;
import software.ulpgc.chess.architecture.operations.CheckMoveOperation;
import software.ulpgc.chess.architecture.operations.CreateGameOperation;
import software.ulpgc.chess.architecture.operations.RetrieveGameOperation;
import software.ulpgc.chess.architecture.ports.GameRepository;
import software.ulpgc.chess.architecture.ports.GameSerializer;
import software.ulpgc.chess.infrastructure.adapters.FEN.FenBoardSerializer;
import software.ulpgc.chess.infrastructure.adapters.FEN.FenPositionSerializer;
import software.ulpgc.chess.infrastructure.adapters.FEN.FenStateSerializer;
import software.ulpgc.chess.infrastructure.adapters.PGN.PgnGameSerializer;
import software.ulpgc.chess.infrastructure.adapters.gateways.HttpMatchDirectory;
import software.ulpgc.chess.infrastructure.adapters.gateways.HttpSessionVerifier;
import software.ulpgc.chess.infrastructure.adapters.http.HttpJsonClient;
import software.ulpgc.chess.infrastructure.adapters.http.OperationHandler;
import software.ulpgc.chess.infrastructure.adapters.persistence.FileGameRepository;
import software.ulpgc.chess.infrastructure.websocket.LiveGameBroadcaster;
import software.ulpgc.chess.infrastructure.websocket.ServerMessages;
import software.ulpgc.chess.infrastructure.websocket.WebChessServer;

import java.nio.file.Path;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** GameService: reglas del ajedrez y partidas en vivo por WebSocket. */
public class Main {
    private static final int SECONDS_PER_PLAYER = 5 * 60;

    public static void main(String[] args) {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "7070"));
        Path gamesDir = Path.of(System.getenv().getOrDefault("GAMES_DIR", "games"));
        String authUrl = System.getenv().getOrDefault("AUTH_URL", "http://127.0.0.1:7072");
        String matchUrl = System.getenv().getOrDefault("MATCH_URL", "http://127.0.0.1:7074");

        Gson gson = new Gson();
        GameRepository games = new FileGameRepository(gamesDir);
        GameSerializer pgn = new PgnGameSerializer(new FenPositionSerializer(new FenBoardSerializer(), new FenStateSerializer()));
        ServerMessages messages = new ServerMessages(new FenBoardSerializer());
        LiveGameBroadcaster broadcaster = new LiveGameBroadcaster(messages);
        LiveGameService liveGames = new LiveGameService(games,
                new HttpMatchDirectory(new HttpJsonClient(matchUrl, gson)),
                new HttpSessionVerifier(new HttpJsonClient(authUrl, gson)),
                broadcaster, SECONDS_PER_PLAYER);
        WebChessServer webChess = new WebChessServer(liveGames, broadcaster, messages);

        Javalin.create(config -> {
            config.routes.post("/api/games", new OperationHandler(new CreateGameOperation(games), gson));
            config.routes.get("/api/games/{id}", new OperationHandler(new RetrieveGameOperation(games, pgn), gson));
            config.routes.get("/api/games/{id}/moves/check", new OperationHandler(new CheckMoveOperation(games), gson));
            config.routes.post("/api/games/{id}/moves", new OperationHandler(new AddMoveOperation(liveGames), gson));
            config.routes.ws("/ws/{gameId}", webChess::configure);
        }).start(port);

        Executors.newSingleThreadScheduledExecutor().scheduleAtFixedRate(liveGames::tick, 1, 1, TimeUnit.SECONDS);
    }
}
