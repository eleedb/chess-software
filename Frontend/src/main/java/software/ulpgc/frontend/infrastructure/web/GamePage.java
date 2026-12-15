package software.ulpgc.frontend.infrastructure.web;

import software.ulpgc.frontend.architecture.application.LiveGame;
import software.ulpgc.frontend.architecture.application.PlayerNames;
import software.ulpgc.frontend.architecture.exception.BackendException;
import software.ulpgc.frontend.architecture.model.GameState;
import software.ulpgc.frontend.architecture.model.PieceType;
import software.ulpgc.frontend.architecture.model.Side;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The game page. It is made of fragments with an id ("board", "banner"...): first the whole page is sent and,
 * when something changes, only the new fragments, which live.js puts in place of the old ones.
 */
class GamePage {
    private static final Map<String, String> END_REASONS = Map.of(
            "CHECKMATE", "Checkmate",
            "STALEMATE", "Stalemate",
            "INSUFFICIENT_MATERIAL", "Insufficient material",
            "FIFTY_MOVE_RULE", "Fifty-move rule",
            "THREEFOLD_REPETITION", "Threefold repetition",
            "RESIGNED", "Resignation",
            "TIMEOUT", "Out of time",
            "ABANDONED", "A player disconnected");

    private final LiveGame game;
    private final PlayerNames names;
    private final BoardHtml board;

    GamePage(LiveGame game, PlayerNames names) {
        this.game = game;
        this.names = names;
        this.board = new BoardHtml(game);
    }

    /** The whole page. The fragments start empty and arrive as soon as live.js connects. */
    static String html(String theme, String roomCode) {
        return Html.page(theme, "<script src=\"/live.js\" defer></script>", """
                <main id="game">
                    <div class="col">
                        <div id="top-player" class="player"></div>
                        <div class="board-box"><div id="board"></div><div id="effect"></div></div>
                        <div id="bottom-player" class="player"></div>
                    </div>
                    <div class="side">
                        <div class="code-box"><small>%s</small><b>%s</b></div>
                        <div id="banner">Connecting…</div>
                        <div id="history"></div>
                        <div id="toast"></div>
                        <div id="resign"></div>
                        <form method="post" action="/game/exit"><button class="ghost wide">Exit to lobby</button></form>
                        <form class="themes" method="post" action="/theme">
                            <button class="ghost" name="theme" value="t-classic">Classic</button>
                            <button class="ghost" name="theme" value="t-green">Green</button>
                            <button class="ghost" name="theme" value="t-blue">Blue</button>
                            <button class="ghost" name="theme" value="t-night">Night</button>
                        </form>
                    </div>
                    <div id="promotion"></div>
                    <div id="sound"></div>
                    <!-- The board forms are submitted in here, so that the page does not reload -->
                    <iframe name="background" hidden></iframe>
                </main>""".formatted(roomCode == null ? "GAME" : "ROOM", roomCode == null ? "—" : Html.escape(roomCode)));
    }

    // ---------- Groups of fragments ----------

    /** Everything that changes with a move. @param newMove true to add the sound and the animation */
    String state(boolean newMove) {
        GameState state = game.state();
        GameState.Capture capture = newMove ? state.lastCapture() : null;
        return player("top-player", "top-clock", game.bottomSide().opposite())
                + player("bottom-player", "bottom-clock", game.bottomSide())
                + board.board(capture != null)
                + piece("effect", capture == null ? "" : board.captureEffect(capture))
                + piece("sound", newMove ? sound(capture != null) : "")
                + piece("banner", banner(state))
                + piece("history", history(state.history()))
                + piece("resign", resignButton())
                + piece("toast", "")
                + promotion();
    }

    /** What changes when a square is selected. */
    String selection() {
        return board.board(false) + promotion();
    }

    String clocks() {
        return clock("top-clock", game.bottomSide().opposite()) + clock("bottom-clock", game.bottomSide());
    }

    static String error(String message) {
        return piece("toast", "<span>" + Html.escape(message) + "</span>");
    }

    static String rejected(String message) {
        return piece("banner", "<span class=\"red\">" + Html.escape(message) + "</span>");
    }

    // ---------- Fragments ----------

    private static String piece(String id, String content) {
        return "<div id=\"%s\">%s</div>".formatted(id, content);
    }

    private String player(String id, String clockId, Side side) {
        return """
                <div id="%s" class="player">
                    <div><div class="name">%s</div><div class="caps">%s</div></div>%s</div>""".formatted(
                id, Html.escape(playerName(side)), captures(side), clock(clockId, side));
    }

    private String playerName(Side side) {
        String you = !game.isSpectator() && side == game.bottomSide() ? " · You" : "";
        try {
            return names.of(game.state().playerId(side)) + " (" + side.label() + ")" + you;
        } catch (BackendException e) {
            return side.label() + you;
        }
    }

    private String captures(Side side) {
        List<PieceType> pieces = game.state().capturedBy(side);
        int advantage = game.state().advantage(side);
        return pieces.stream().sorted()
                .map(type -> "<span class=\"cp %s\">%s</span>".formatted(BoardHtml.css(side.opposite()), BoardHtml.glyph(type)))
                .collect(Collectors.joining())
                + (advantage > 0 ? "<span class=\"adv\">+" + advantage + "</span>" : "");
    }

    private String clock(String id, Side side) {
        int seconds = game.secondsLeft(side);
        boolean ticking = game.isRunning() && game.state().turn() == side;
        String css = !ticking ? "" : seconds <= 30 ? "low" : "active";
        return "<div id=\"%s\" class=\"clock %s\">%02d:%02d</div>".formatted(id, css, seconds / 60, seconds % 60);
    }

    private String banner(GameState state) {
        if (state.over()) return result(state);
        if (!state.started())
            return colored("blue", game.isSpectator() ? "⏳ Waiting for the players…" : "⏳ Waiting for the rival to connect…");
        String check = state.inCheck() ? colored("red", "⚠️ Check!") + " " : "";
        if (game.isSpectator()) return check + "👁 Spectator · Turn: " + state.turn().label();
        return check + (game.isMyTurn() ? colored("green", "🟢 Your turn") : "Rival's turn");
    }

    private String result(GameState state) {
        String reason = " · " + END_REASONS.getOrDefault(state.status(), state.status());
        if (state.winner() == null) return "Draw" + reason;
        if (game.isSpectator()) return "🏆 Winner: " + state.winner().label() + reason;
        return (state.winner() == game.bottomSide() ? colored("green", "🏆 You win!") : colored("red", "You lose")) + reason;
    }

    private static String colored(String color, String text) {
        return "<span class=\"%s\">%s</span>".formatted(color, text);
    }

    /** From the last move to the first: the CSS reverses them, so the last one is always visible. */
    private static String history(List<String> moves) {
        StringBuilder rows = new StringBuilder();
        for (int i = moves.size() - 1 - (moves.size() + 1) % 2; i >= 0; i -= 2)
            rows.append("<div><span class=\"n\">%d.</span><span>%s</span><span>%s</span></div>".formatted(
                    i / 2 + 1, moves.get(i), i + 1 < moves.size() ? moves.get(i + 1) : ""));
        return rows.toString();
    }

    private String resignButton() {
        if (!game.isRunning() || game.isSpectator()) return "";
        return """
                <form method="post" action="/game/resign" target="background">
                    <button class="ghost wide">Resign</button></form>""";
    }

    private String promotion() {
        return piece("promotion", !game.isPromoting() ? "" : """
                <form class="box" method="post" action="/game/promote" target="background">
                    <div>Choose the promotion piece</div>
                    <button name="piece" value="Q">♛</button><button name="piece" value="R">♜</button>
                    <button name="piece" value="B">♝</button><button name="piece" value="N">♞</button>
                </form>""");
    }

    private static String sound(boolean capture) {
        return "<audio autoplay src=\"/%s.wav\"></audio>".formatted(capture ? "capture" : "move");
    }
}
