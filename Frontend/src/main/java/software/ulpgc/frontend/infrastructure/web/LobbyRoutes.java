package software.ulpgc.frontend.infrastructure.web;

import io.javalin.config.RoutesConfig;
import io.javalin.http.Context;
import software.ulpgc.frontend.architecture.application.Lobby;
import software.ulpgc.frontend.architecture.model.User;

import java.util.Optional;
import java.util.function.Function;

import static software.ulpgc.frontend.infrastructure.web.Sessions.field;

/** The lobby, the rooms and the PGN of the games played. */
class LobbyRoutes {
    private final Sessions sessions;

    LobbyRoutes(Sessions sessions) {
        this.sessions = sessions;
    }

    void addTo(RoutesConfig routes) {
        routes.get("/", sessions.withUser(ctx -> {
            UserSession session = sessions.of(ctx);
            User user = session.user();
            ctx.html(LobbyPage.lobby(session.theme(), user.username(), session.lobby().gamesOf(user.userId()),
                    session.takeMessage()));
        }));
        routes.post("/rooms", sessions.withUser(ctx -> {
            sessions.of(ctx).waitIn(sessions.of(ctx).lobby().openRoom());
            ctx.redirect("/room");
        }));
        routes.get("/room", sessions.withUser(this::waitForRival));
        routes.post("/room/cancel", sessions.withUser(ctx -> {
            UserSession session = sessions.of(ctx);
            String code = session.waitingRoom();
            session.waitIn(null);
            if (code != null) session.lobby().closeRoom(code);
            ctx.redirect("/");
        }));
        routes.post("/join", sessions.withUser(ctx -> enterWithCode(ctx, sessions.of(ctx).lobby()::join)));
        routes.post("/watch", sessions.withUser(ctx -> enterWithCode(ctx, sessions.of(ctx).lobby()::watch)));
        routes.post("/open", sessions.withUser(ctx -> enterGame(ctx, field(ctx, "gameId"), null)));
        routes.get("/pgn", sessions.withUser(ctx -> {
            UserSession session = sessions.of(ctx);
            String gameId = Optional.ofNullable(ctx.queryParam("gameId")).orElse("");
            ctx.html(LobbyPage.pgn(session.theme(), session.lobby().pgnOf(session.user().userId(), gameId)));
        }));
    }

    /** The waiting page reloads itself: once the rival has joined, it moves on to the game. */
    private void waitForRival(Context ctx) {
        UserSession session = sessions.of(ctx);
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
        sessions.of(ctx).enterGame(gameId, roomCode);
        ctx.redirect("/game");
    }
}
