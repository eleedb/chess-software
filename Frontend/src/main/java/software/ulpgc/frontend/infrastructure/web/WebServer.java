package software.ulpgc.frontend.infrastructure.web;

import io.javalin.Javalin;
import io.javalin.config.RoutesConfig;
import io.javalin.http.Context;
import io.javalin.http.Handler;
import io.javalin.http.HttpStatus;
import io.javalin.http.sse.SseClient;
import org.eclipse.jetty.http.HttpCookie;
import org.eclipse.jetty.ee10.servlet.SessionHandler;
import software.ulpgc.frontend.architecture.application.Lobby;
import software.ulpgc.frontend.architecture.exception.BackendException;
import software.ulpgc.frontend.architecture.exception.UnauthorizedException;
import software.ulpgc.frontend.architecture.model.User;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Las rutas de la web. Las GET enseñan una página; las POST hacen algo y después mandan a otra página.
 * Cada navegador tiene su {@link UserSession}, que se encuentra con una cookie.
 */
public class WebServer {
    private static final int SESSION_SECONDS = 12 * 60 * 60; // lo mismo que dura el token
    private static final Set<String> THEMES = Set.of("t-classic", "t-green", "t-blue", "t-night");

    private final Function<String, UserSession> newSession;

    /** @param newSession crea la sesión de un navegador nuevo a partir de su dirección IP */
    public WebServer(Function<String, UserSession> newSession) {
        this.newSession = newSession;
    }

    public Javalin start(int port) {
        return Javalin.create(config -> {
            config.staticFiles.add("/public");
            config.jetty.modifyServletContextHandler(handler -> handler.setSessionHandler(sessionHandler()));
            accountRoutes(config.routes);
            lobbyRoutes(config.routes);
            gameRoutes(config.routes);
            config.routes.exception(UnauthorizedException.class, this::onUnauthorized);
            config.routes.exception(BackendException.class, this::onError);
        }).start(port);
    }

    /** La cookie no se puede leer con JavaScript ni se envía desde otras webs. */
    private static SessionHandler sessionHandler() {
        SessionHandler handler = new SessionHandler();
        handler.setHttpOnly(true);
        handler.setSameSite(HttpCookie.SameSite.STRICT);
        handler.setMaxInactiveInterval(SESSION_SECONDS);
        return handler;
    }

    // ---------- Cuenta ----------

    private void accountRoutes(RoutesConfig routes) {
        routes.get("/login", ctx -> show(ctx, AccountPages::login));
        routes.get("/register", ctx -> show(ctx, AccountPages::register));
        routes.get("/forgot", ctx -> show(ctx, AccountPages::forgot));
        routes.get("/reset", ctx -> show(ctx, AccountPages::reset));

        routes.post("/login", ctx -> login(ctx));
        routes.post("/register", ctx -> {
            session(ctx).accounts().register(field(ctx, "username"), field(ctx, "email"), ctx.formParam("password"));
            login(ctx);
        });
        routes.post("/forgot", ctx -> {
            session(ctx).accounts().requestPasswordReset(field(ctx, "email"));
            ctx.redirect("/reset");
        });
        routes.post("/reset", ctx -> {
            UserSession session = session(ctx);
            session.accounts().resetPassword(field(ctx, "code"), ctx.formParam("password"));
            session.show("Contraseña cambiada. Ya puedes entrar.", true);
            ctx.redirect("/login");
        });
        routes.post("/logout", ctx -> {
            UserSession session = session(ctx);
            session.logout();
            ctx.redirect("/login");
            session.accounts().logout();
        });
        routes.post("/delete-account", withUser(ctx -> {
            UserSession session = session(ctx);
            session.accounts().delete(session.user().userId());
            session.logout();
            session.show("Tu cuenta se ha eliminado.", true);
            ctx.redirect("/login");
        }));
    }

    private void login(Context ctx) {
        UserSession session = session(ctx);
        User user = session.accounts().login(field(ctx, "username"), ctx.formParam("password"));
        ctx.req().changeSessionId(); // una cookie anterior al login deja de valer
        session.login(user);
        ctx.redirect("/");
    }

    private void show(Context ctx, BiFunction<String, Html.Message, String> page) {
        UserSession session = session(ctx);
        ctx.html(page.apply(session.theme(), session.takeMessage()));
    }

    // ---------- Lobby y salas ----------

    private void lobbyRoutes(RoutesConfig routes) {
        routes.get("/", withUser(ctx -> {
            UserSession session = session(ctx);
            User user = session.user();
            ctx.html(LobbyPage.lobby(session.theme(), user.username(), session.lobby().gamesOf(user.userId()),
                    session.takeMessage()));
        }));
        routes.post("/rooms", withUser(ctx -> {
            session(ctx).waitIn(session(ctx).lobby().openRoom());
            ctx.redirect("/room");
        }));
        routes.get("/room", withUser(this::waitForRival));
        routes.post("/room/cancel", withUser(ctx -> {
            UserSession session = session(ctx);
            String code = session.waitingRoom();
            session.waitIn(null);
            if (code != null) session.lobby().closeRoom(code);
            ctx.redirect("/");
        }));
        routes.post("/join", withUser(ctx -> enterWithCode(ctx, session(ctx).lobby()::join)));
        routes.post("/watch", withUser(ctx -> enterWithCode(ctx, session(ctx).lobby()::watch)));
        routes.post("/open", withUser(ctx -> enterGame(ctx, field(ctx, "gameId"), null)));
        routes.get("/pgn", withUser(ctx -> {
            UserSession session = session(ctx);
            String gameId = Optional.ofNullable(ctx.queryParam("gameId")).orElse("");
            ctx.html(LobbyPage.pgn(session.theme(), session.lobby().pgnOf(session.user().userId(), gameId)));
        }));
    }

    /** La página de espera se recarga sola: cuando el rival ya ha entrado, se pasa a la partida. */
    private void waitForRival(Context ctx) {
        UserSession session = session(ctx);
        String code = session.waitingRoom();
        if (code == null) {
            ctx.redirect("/");
            return;
        }
        Optional<String> gameId = session.lobby().startedGame(code);
        if (gameId.isPresent()) enterGame(ctx, gameId.get(), code);
        else ctx.html(LobbyPage.waiting(session.theme(), code));
    }

    private void enterWithCode(Context ctx, Function<String, String> action) {
        String code = field(ctx, "code");
        enterGame(ctx, action.apply(code), Lobby.valid(code));
    }

    private void enterGame(Context ctx, String gameId, String roomCode) {
        session(ctx).enterGame(gameId, roomCode);
        ctx.redirect("/game");
    }

    // ---------- Partida ----------

    private void gameRoutes(RoutesConfig routes) {
        routes.get("/game", withUser(ctx -> {
            UserSession session = session(ctx);
            GameScreen screen = session.screen();
            if (screen == null) ctx.redirect("/");
            else ctx.html(GamePage.html(session.theme(), screen.game().roomCode()));
        }));
        routes.sse("/game/events", this::connect);
        routes.post("/game/select", withGame((ctx, screen) -> screen.game().select(field(ctx, "square"))));
        routes.post("/game/promote", withGame((ctx, screen) -> screen.game().promote(field(ctx, "piece"))));
        routes.post("/game/resign", withGame((ctx, screen) -> screen.game().resign()));
        routes.post("/game/exit", ctx -> {
            session(ctx).exitGame();
            ctx.redirect("/");
        });
        routes.post("/theme", ctx -> {
            String theme = field(ctx, "theme");
            if (THEMES.contains(theme)) session(ctx).useTheme(theme);
            ctx.redirect("/game");
        });
    }

    private void connect(SseClient browser) {
        GameScreen screen = session(browser.ctx()).screen();
        if (screen != null) screen.connect(browser);
        else browser.close();
    }

    // ---------- Ayudas ----------

    private UserSession session(Context ctx) {
        UserSession session = ctx.sessionAttribute("user");
        if (session == null) {
            String ipFromNginx = ctx.header("X-Real-IP");
            session = newSession.apply(ipFromNginx == null ? ctx.ip() : ipFromNginx);
            ctx.sessionAttribute("user", session);
        }
        return session;
    }

    private static String field(Context ctx, String name) {
        return Optional.ofNullable(ctx.formParam(name)).orElse("").trim();
    }

    /** Páginas para las que hay que haber entrado. */
    private Handler withUser(Consumer<Context> action) {
        return ctx -> {
            if (session(ctx).user() == null) ctx.redirect("/login");
            else action.accept(ctx);
        };
    }

    /** Acciones del tablero: responden 204 (sin contenido) y el cambio llega a la página por SSE. */
    private Handler withGame(BiConsumer<Context, GameScreen> action) {
        return ctx -> {
            GameScreen screen = session(ctx).screen();
            if (screen != null) action.accept(ctx, screen);
            ctx.status(HttpStatus.NO_CONTENT);
        };
    }

    /** Contraseña incorrecta, o sesión caducada en cualquier otra página. */
    private void onUnauthorized(UnauthorizedException error, Context ctx) {
        UserSession session = session(ctx);
        session.logout();
        session.show(error.getMessage(), false);
        ctx.redirect("/login");
    }

    /** Vuelve a la misma página de acceso, o al lobby, con el mensaje de error. */
    private void onError(BackendException error, Context ctx) {
        UserSession session = session(ctx);
        session.show(error.getMessage(), false);
        if (session.user() == null) {
            ctx.redirect(ctx.path());
            return;
        }
        session.waitIn(null);
        if (ctx.path().equals("/")) ctx.html(LobbyPage.lobby(session.theme(), session.user().username(),
                List.of(), session.takeMessage())); // no se ha podido cargar el histórico
        else ctx.redirect("/");
    }
}
