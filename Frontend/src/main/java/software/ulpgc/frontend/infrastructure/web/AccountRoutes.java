package software.ulpgc.frontend.infrastructure.web;

import io.javalin.config.RoutesConfig;
import io.javalin.http.Context;
import software.ulpgc.frontend.architecture.model.User;

import java.util.function.BiFunction;

import static software.ulpgc.frontend.infrastructure.web.Sessions.field;

/** Login, registration, password recovery, logout and account deletion. */
class AccountRoutes {
    private final Sessions sessions;

    AccountRoutes(Sessions sessions) {
        this.sessions = sessions;
    }

    void addTo(RoutesConfig routes) {
        routes.get("/login", ctx -> show(ctx, AccountPages::login));
        routes.get("/register", ctx -> show(ctx, AccountPages::register));
        routes.get("/forgot", ctx -> show(ctx, AccountPages::forgot));
        routes.get("/reset", ctx -> show(ctx, AccountPages::reset));

        routes.post("/login", ctx -> login(ctx));
        routes.post("/register", ctx -> {
            sessions.of(ctx).accounts().register(field(ctx, "username"), field(ctx, "email"), ctx.formParam("password"));
            login(ctx);
        });
        routes.post("/forgot", ctx -> {
            sessions.of(ctx).accounts().requestPasswordReset(field(ctx, "email"));
            ctx.redirect("/reset");
        });
        routes.post("/reset", ctx -> {
            UserSession session = sessions.of(ctx);
            session.accounts().resetPassword(field(ctx, "code"), ctx.formParam("password"));
            session.show("Password changed. You can log in now.", true);
            ctx.redirect("/login");
        });
        routes.post("/logout", ctx -> {
            UserSession session = sessions.of(ctx);
            session.logout();
            ctx.redirect("/login");
            session.accounts().logout();
        });
        routes.post("/delete-account", sessions.withUser(ctx -> {
            UserSession session = sessions.of(ctx);
            session.accounts().delete(session.user().userId());
            session.logout();
            session.show("Your account has been deleted.", true);
            ctx.redirect("/login");
        }));
    }

    private void login(Context ctx) {
        UserSession session = sessions.of(ctx);
        User user = session.accounts().login(field(ctx, "username"), ctx.formParam("password"));
        ctx.req().changeSessionId(); // a cookie from before the login is no longer valid
        session.login(user);
        ctx.redirect("/");
    }

    private void show(Context ctx, BiFunction<String, Html.Message, String> page) {
        UserSession session = sessions.of(ctx);
        ctx.html(page.apply(session.theme(), session.takeMessage()));
    }
}
