package software.ulpgc.frontend.infrastructure.web;

import io.javalin.Javalin;
import io.javalin.http.Context;
import org.eclipse.jetty.http.HttpCookie;
import org.eclipse.jetty.ee10.servlet.SessionHandler;
import software.ulpgc.frontend.architecture.exception.BackendException;
import software.ulpgc.frontend.architecture.exception.UnauthorizedException;

import java.util.List;
import java.util.function.Function;

/**
 * The web server: it gathers the routes and handles their errors.
 * GET routes show a page; POST routes do something and then redirect to another page.
 * Each browser has its own {@link UserSession}, which is found through a cookie.
 */
public class WebServer {
    private static final int SESSION_SECONDS = 12 * 60 * 60; // as long as the token lasts

    private final Sessions sessions;

    /** @param newSession creates the session of a new browser from its IP address */
    public WebServer(Function<String, UserSession> newSession) {
        this.sessions = new Sessions(newSession);
    }

    public Javalin start(int port) {
        return Javalin.create(config -> {
            config.staticFiles.add("/public");
            config.jetty.modifyServletContextHandler(handler -> handler.setSessionHandler(sessionHandler()));
            new AccountRoutes(sessions).addTo(config.routes);
            new LobbyRoutes(sessions).addTo(config.routes);
            new GameRoutes(sessions).addTo(config.routes);
            config.routes.exception(UnauthorizedException.class, this::onUnauthorized);
            config.routes.exception(BackendException.class, this::onError);
        }).start(port);
    }

    /** The cookie cannot be read from JavaScript and is not sent from other sites. */
    private static SessionHandler sessionHandler() {
        SessionHandler handler = new SessionHandler();
        handler.setHttpOnly(true);
        handler.setSameSite(HttpCookie.SameSite.STRICT);
        handler.setMaxInactiveInterval(SESSION_SECONDS);
        return handler;
    }

    /** Wrong password, or expired session on any other page. */
    private void onUnauthorized(UnauthorizedException error, Context ctx) {
        UserSession session = sessions.of(ctx);
        session.logout();
        session.show(error.getMessage(), false);
        ctx.redirect("/login");
    }

    /** Returns to the same access page, or to the lobby, with the error message. */
    private void onError(BackendException error, Context ctx) {
        UserSession session = sessions.of(ctx);
        session.show(error.getMessage(), false);
        if (session.user() == null) {
            ctx.redirect(ctx.path());
            return;
        }
        session.waitIn(null);
        if (ctx.path().equals("/")) ctx.html(LobbyPage.lobby(session.theme(), session.user().username(),
                List.of(), session.takeMessage())); // the history could not be loaded
        else ctx.redirect("/");
    }
}
