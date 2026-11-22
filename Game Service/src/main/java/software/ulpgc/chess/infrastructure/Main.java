package software.ulpgc.chess.infrastructure;

import com.google.gson.Gson;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.staticfiles.Location;
import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.application.GameLocks;
import software.ulpgc.chess.architecture.application.LiveGameService;
import software.ulpgc.chess.architecture.model.live.LiveGame;
import software.ulpgc.chess.architecture.operations.CreateGameOperation;
import software.ulpgc.chess.architecture.operations.RetrieveGameOperation;
import software.ulpgc.chess.architecture.operations.UpdateGameOperation;
import software.ulpgc.chess.architecture.ports.GameCodec;
import software.ulpgc.chess.architecture.ports.GameStore;
import software.ulpgc.chess.architecture.ports.LiveGameRepository;
import software.ulpgc.chess.infrastructure.adapters.FEN.FenBoardSerializer;
import software.ulpgc.chess.infrastructure.adapters.FileGameStore;
import software.ulpgc.chess.infrastructure.adapters.InMemoryLiveGameRepository;
import software.ulpgc.chess.infrastructure.adapters.JavalinContextInput;
import software.ulpgc.chess.infrastructure.adapters.JsonGameCodec;
import software.ulpgc.chess.infrastructure.adapters.gateways.HttpMatchDirectory;
import software.ulpgc.chess.infrastructure.adapters.gateways.HttpSessionVerifier;
import software.ulpgc.chess.infrastructure.adapters.http.HttpJsonClient;
import software.ulpgc.chess.infrastructure.network.ClockTicker;
import software.ulpgc.chess.infrastructure.network.LiveGameBroadcaster;
import software.ulpgc.chess.infrastructure.network.WebChessServer;
import software.ulpgc.chess.infrastructure.network.protocol.ClientCommandParser;
import software.ulpgc.chess.infrastructure.network.protocol.ServerMessages;

import java.io.File;

/**
 * GameService: reglas del ajedrez y almacenamiento de partidas.
 * Expone la misma partida guardada de dos formas:
 * <ul>
 *   <li>API REST /api/games (crear, consultar, mover) — la usa MatchService para crear partidas.</li>
 *   <li>WebSocket /ws/{gameId} (primer mensaje: AUTH &lt;token&gt;) — juego en tiempo real con reloj, y modo espectador.</li>
 * </ul>
 * También sirve la página web (src/main/resources/public).
 */
public class Main {
    public static void main(String[] args) {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "7070"));
        File gamesDir = new File(System.getenv().getOrDefault("GAMES_DIR", "games"));
        String authUrl = System.getenv().getOrDefault("AUTH_URL", "http://127.0.0.1:7072");
        String matchUrl = System.getenv().getOrDefault("MATCH_URL", "http://127.0.0.1:7074");

        Gson gson = new Gson();
        GameStore store = new FileGameStore(gamesDir);
        GameCodec codec = new JsonGameCodec();
        GameLocks locks = new GameLocks();
        LiveGameRepository liveGames = new InMemoryLiveGameRepository();

        Operation create = new CreateGameOperation(store, codec);
        Operation retrieve = new RetrieveGameOperation(store);
        Operation update = new UpdateGameOperation(store, codec, locks, liveGames);

        ServerMessages messages = new ServerMessages(new FenBoardSerializer());
        LiveGameBroadcaster broadcaster = new LiveGameBroadcaster(messages);
        LiveGameService liveGameService = new LiveGameService(liveGames, store, codec,
                new HttpMatchDirectory(new HttpJsonClient(matchUrl, gson)),
                new HttpSessionVerifier(new HttpJsonClient(authUrl, gson)),
                broadcaster, locks, LiveGame.DEFAULT_SECONDS_PER_PLAYER);
        WebChessServer webChess = new WebChessServer(liveGameService, broadcaster, messages, new ClientCommandParser());

        Javalin.create(config -> {
            config.staticFiles.add("/public", Location.CLASSPATH);
            config.routes.post("/api/games", ctx -> run(create, ctx));
            config.routes.get("/api/games/{id}", ctx -> run(retrieve, ctx));
            config.routes.post("/api/games/{id}/moves", ctx -> run(update, ctx));
            config.routes.ws("/ws/{gameId}", webChess::configure);
        }).start(port);

        new ClockTicker(liveGameService).start();
        System.out.println("GameService en http://localhost:" + port);
    }

    private static void run(Operation op, Context ctx) {
        Operation.Output out = op.execute(new JavalinContextInput(ctx));
        ctx.status(out.status()).contentType("application/json").result(out.result());
    }
}
