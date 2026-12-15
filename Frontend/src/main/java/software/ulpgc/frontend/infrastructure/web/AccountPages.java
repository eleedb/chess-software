package software.ulpgc.frontend.infrastructure.web;

import software.ulpgc.frontend.infrastructure.web.Html.Message;

/** Access pages: logging in, creating an account and recovering the password. */
final class AccountPages {
    private AccountPages() {
    }

    static String login(String theme, Message message) {
        return card(theme, message, """
                <div class="tabs"><a class="on" href="/login">Log in</a><a href="/register">Create account</a></div>
                <form class="stack" method="post" action="/login">
                    <input name="username" placeholder="Username or email" autocomplete="username" required autofocus>
                    <input name="password" type="password" placeholder="Password" autocomplete="current-password" required>
                    <button>Log in</button>
                    <a href="/forgot">Forgot your password?</a>
                </form>""");
    }

    static String register(String theme, Message message) {
        return card(theme, message, """
                <div class="tabs"><a href="/login">Log in</a><a class="on" href="/register">Create account</a></div>
                <form class="stack" method="post" action="/register">
                    <input name="username" placeholder="Username (3-20 letters, numbers or _)" autocomplete="username" required autofocus>
                    <input name="email" type="email" placeholder="Email" autocomplete="email" required>
                    <input name="password" type="password" placeholder="Password (8+ characters, letters and numbers)" autocomplete="new-password" required>
                    <button>Create account</button>
                    <small>With your account you can watch games as a spectator. You become a player when you play your first game.</small>
                </form>""");
    }

    static String forgot(String theme, Message message) {
        return card(theme, message, """
                <form class="stack" method="post" action="/forgot">
                    <p class="sub">We will send you a code to choose a new password.</p>
                    <input name="email" type="email" placeholder="Your account email" required autofocus>
                    <button>Send code</button>
                    <a href="/login">Back</a>
                </form>""");
    }

    static String reset(String theme, Message message) {
        return card(theme, message, """
                <form class="stack" method="post" action="/reset">
                    <p class="sub">If the email is registered, you will receive a code. Enter it here with your new password.</p>
                    <input name="code" placeholder="Code received" autocomplete="one-time-code" required autofocus>
                    <input name="password" type="password" placeholder="New password" autocomplete="new-password" required>
                    <button>Change password</button>
                    <a href="/login">Back</a>
                </form>""");
    }

    private static String card(String theme, Message message, String content) {
        return Html.page(theme, """
                <main class="card">
                    <h1>♞ ULPGC Chess</h1>
                    <p class="sub">Real-time multiplayer chess</p>
                    %s
                    %s
                </main>""".formatted(content, Html.message(message)));
    }
}
