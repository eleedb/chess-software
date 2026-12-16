package software.ulpgc.frontend.infrastructure.web;

import io.javalin.config.RoutesConfig;
import io.javalin.http.Context;
import io.javalin.http.Handler;
import io.javalin.http.HttpStatus;
import io.javalin.http.sse.SseClient;

import java.util.Set;
import java.util.function.BiConsumer;

import static software.ulpgc.frontend.infrastructure.web.Sessions.field;

/** The game page, its events and the actions on the board. */
class GameRoutes {
    private static final Set<String> THEMES = Set.of("t-classic", "t-green", "t-blue", "t-night");

    private final Sessions sessions;

    GameRoutes(Sessions sessions) {
        this.sessions = sessions;
    }

    void addTo(RoutesConfig routes) {
        routes.get("/game", sessions.withUser(ctx -> {
            UserSession session = sessions.of(ctx);
            GameScreen screen = session.screen();
            if (screen == null) ctx.redirect("/");
            else ctx.html(GamePage.html(session.theme(), screen.game().roomCode()));
        }));
        routes.sse("/game/events", this::connect);
        routes.post("/game/select", withGame((ctx, screen) -> screen.game().select(field(ctx, "square"))));
        routes.post("/game/promote", withGame((ctx, screen) -> screen.game().promote(field(ctx, "piece"))));
        routes.post("/game/resign", withGame((ctx, screen) -> screen.game().resign()));
        routes.post("/game/exit", ctx -> {
            sessions.of(ctx).exitGame();
            ctx.redirect("/");
        });
        routes.post("/theme", ctx -> {
            String theme = field(ctx, "theme");
            if (THEMES.contains(theme)) sessions.of(ctx).useTheme(theme);
            ctx.redirect("/game");
        });
    }

    private void connect(SseClient browser) {
        GameScreen screen = sessions.of(browser.ctx()).screen();
        if (screen != null) screen.connect(browser);
        else browser.close();
    }

    /** Board actions: they answer 204 (no content) and the change reaches the page over SSE. */
    private Handler withGame(BiConsumer<Context, GameScreen> action) {
        return ctx -> {
            GameScreen screen = sessions.of(ctx).screen();
            if (screen != null) action.accept(ctx, screen);
            ctx.status(HttpStatus.NO_CONTENT);
        };
    }
}
