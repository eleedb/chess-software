package software.ulpgc.frontend.infrastructure.web;

import software.ulpgc.frontend.architecture.model.PlayedGame;
import software.ulpgc.frontend.infrastructure.web.Html.Message;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/** Lobby: crear sala, unirse o mirar con un código, histórico de partidas y cuenta. */
final class LobbyPage {
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.systemDefault());

    private LobbyPage() {
    }

    static String lobby(String theme, String username, List<PlayedGame> games, Message message) {
        return Html.page(theme, """
                <main class="card">
                    <div class="who"><span>Hola, <b>%s</b></span>
                        <form method="post" action="/logout"><button class="link">Cerrar sesión</button></form></div>
                    <form method="post" action="/rooms"><button class="wide">Crear sala</button></form>
                    <div class="or">ÚNETE O MIRA CON UN CÓDIGO</div>
                    <form class="row" method="post" action="/join">
                        <input name="code" class="code" maxlength="4" placeholder="CÓDIGO" autocomplete="off" required>
                        <button>Jugar</button>
                        <button class="ghost" formaction="/watch">Mirar</button>
                    </form>
                    %s
                    <div class="or">MIS PARTIDAS</div>
                    <form id="my-games" method="post" action="/open">%s</form>
                    <details>
                        <summary>Darme de baja</summary>
                        <form method="post" action="/delete-account">
                            <p>¿Seguro que quieres borrar tu cuenta? Tus partidas jugadas se conservarán.</p>
                            <button class="danger">Sí, borrar mi cuenta</button>
                        </form>
                    </details>
                </main>""".formatted(Html.escape(username), Html.message(message), rows(games)));
    }

    private static String rows(List<PlayedGame> games) {
        if (games.isEmpty()) return "<small>Aún no has jugado ninguna partida.</small>";
        return games.stream().map(LobbyPage::row).collect(Collectors.joining());
    }

    private static String row(PlayedGame game) {
        return """
                <div><span>vs <b>%1$s</b> · %2$s · %3$s</span>
                    <span><button class="link" name="gameId" value="%4$s">Abrir</button>
                    <button class="link" name="gameId" value="%4$s" formaction="/pgn" formmethod="get">Ver PGN</button></span></div>""".formatted(
                Html.escape(game.rival()), game.side().label(), DATE.format(game.createdAt()), Html.escape(game.gameId()));
    }

    /** El texto de una partida en PGN, para leerlo o copiarlo. */
    static String pgn(String theme, String pgn) {
        return Html.page(theme, """
                <main class="card">
                    <p class="sub">Movimientos de la partida (PGN)</p>
                    <pre class="pgn">%s</pre>
                    <form action="/"><button class="ghost">Volver</button></form>
                </main>""".formatted(Html.escape(pgn)));
    }

    /** Sala de espera. La página se recarga sola cada 2 segundos para ver si ya ha entrado el rival. */
    static String waiting(String theme, String code) {
        return Html.page(theme, "<meta http-equiv=\"refresh\" content=\"2\">", """
                <main class="card">
                    <p class="sub">Comparte este código con tu rival:</p>
                    <div class="bigcode">%s</div>
                    <p class="sub">⏳ Esperando a que se una…</p>
                    <form method="post" action="/room/cancel"><button class="ghost">Cancelar sala</button></form>
                </main>""".formatted(Html.escape(code)));
    }
}
