package software.ulpgc.frontend.infrastructure.web;

import io.javalin.http.Context;
import io.javalin.http.Handler;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

/** Finds the {@link UserSession} of each browser, and what the routes need from a request. */
class Sessions {
    private final Function<String, UserSession> newSession;

    Sessions(Function<String, UserSession> newSession) {
        this.newSession = newSession;
    }

    UserSession of(Context ctx) {
        UserSession session = ctx.sessionAttribute("user");
        if (session == null) {
            String ipFromNginx = ctx.header("X-Real-IP");
            session = newSession.apply(ipFromNginx == null ? ctx.ip() : ipFromNginx);
            ctx.sessionAttribute("user", session);
        }
        return session;
    }

    static String field(Context ctx, String name) {
        return Optional.ofNullable(ctx.formParam(name)).orElse("").trim();
    }

    /** Pages that require being logged in. */
    Handler withUser(Consumer<Context> action) {
        return ctx -> {
            if (of(ctx).user() == null) ctx.redirect("/login");
            else action.accept(ctx);
        };
    }
}
