package software.ulpgc.frontend.infrastructure.web;

import software.ulpgc.frontend.architecture.model.PlayedGame;
import software.ulpgc.frontend.infrastructure.web.Html.Message;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/** Lobby: creating a room, joining or watching with a code, game history and account. */
final class LobbyPage {
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.systemDefault());

    private LobbyPage() {
    }

    static String lobby(String theme, String username, List<PlayedGame> games, Message message) {
        return Html.page(theme, """
                <main class="card">
                    <div class="who"><span>Hello, <b>%s</b></span>
                        <form method="post" action="/logout"><button class="link">Log out</button></form></div>
                    <form method="post" action="/rooms"><button class="wide">Create room</button></form>
                    <div class="or">JOIN OR WATCH WITH A CODE</div>
                    <form class="row" method="post" action="/join">
                        <input name="code" class="code" maxlength="4" placeholder="CODE" autocomplete="off" required>
                        <button>Play</button>
                        <button class="ghost" formaction="/watch">Watch</button>
                    </form>
                    %s
                    <div class="or">MY GAMES</div>
                    <form id="my-games" method="post" action="/open">%s</form>
                    <details>
                        <summary>Delete my account</summary>
                        <form method="post" action="/delete-account">
                            <p>Are you sure you want to delete your account? The games you have played will be kept.</p>
                            <button class="danger">Yes, delete my account</button>
                        </form>
                    </details>
                </main>""".formatted(Html.escape(username), Html.message(message), rows(games)));
    }

    private static String rows(List<PlayedGame> games) {
        if (games.isEmpty()) return "<small>You have not played any games yet.</small>";
        return games.stream().map(LobbyPage::row).collect(Collectors.joining());
    }

    private static String row(PlayedGame game) {
        return """
                <div><span>vs <b>%1$s</b> · %2$s · %3$s</span>
                    <span><button class="link" name="gameId" value="%4$s">Open</button>
                    <button class="link" name="gameId" value="%4$s" formaction="/pgn" formmethod="get">View PGN</button></span></div>""".formatted(
                Html.escape(game.rival()), game.side().label(), DATE.format(game.createdAt()), Html.escape(game.gameId()));
    }

    /** The text of a game in PGN, to read or copy. */
    static String pgn(String theme, String pgn) {
        return Html.page(theme, """
                <main class="card">
                    <p class="sub">Game moves (PGN)</p>
                    <pre class="pgn">%s</pre>
                    <form action="/"><button class="ghost">Back</button></form>
                </main>""".formatted(Html.escape(pgn)));
    }

    /** Waiting room. The page reloads itself every 2 seconds to check whether the rival has joined. */
    static String waiting(String theme, String code) {
        return Html.page(theme, "<meta http-equiv=\"refresh\" content=\"2\">", """
                <main class="card">
                    <p class="sub">Share this code with your rival:</p>
                    <div class="bigcode">%s</div>
                    <p class="sub">⏳ Waiting for them to join…</p>
                    <form method="post" action="/room/cancel"><button class="ghost">Cancel room</button></form>
                </main>""".formatted(Html.escape(code)));
    }
}
