package tests;

import io.javalin.Javalin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.frontend.infrastructure.mock.MockBackend;
import software.ulpgc.frontend.infrastructure.web.UserSession;
import software.ulpgc.frontend.infrastructure.web.WebServer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/** Las páginas, pedidas como lo haría un navegador (con cookies) y con MockBackend detrás. */
class WebServerTest {
    private final Javalin server = new WebServer(ip -> {
        MockBackend backend = new MockBackend(0);
        return new UserSession(backend, backend, backend);
    }).start(0);
    private final HttpClient browser = HttpClient.newBuilder()
            .cookieHandler(new CookieManager()).followRedirects(HttpClient.Redirect.NORMAL).build();

    @AfterEach void stop() {
        server.stop();
    }

    @Test void withoutLoginTheLobbyAsksForIt() throws Exception {
        assertThat(get("/")).contains("action=\"/login\"");
    }

    @Test void usernamesAreNotInterpretedAsHtml() throws Exception {
        assertThat(login("<script>alert(1)</script>")).contains("&lt;script&gt;").doesNotContain("<script>alert");
    }

    @Test void errorsAreShownInTheLobby() throws Exception {
        login("ana");
        assertThat(post("/join", "code=abc")).contains("Introduce un código de 4 caracteres.");
    }

    @Test void theThemeIsRemembered() throws Exception {
        login("ana");
        post("/theme", "theme=t-night");
        assertThat(get("/")).contains("class=\"t-night\"");
        post("/theme", "theme=otro");
        assertThat(get("/")).contains("class=\"t-night\"");
    }

    /** Se captura la dama rival: la página recibe el tablero, el sonido y la animación. */
    @Test void aCaptureArrivesWithSoundAndAnimation() throws Exception {
        login("ana");
        assertThat(post("/rooms", "")).contains("id=\"game\""); // el rival de prueba entra al momento
        try (BufferedReader events = events()) {
            assertThat(next(events, "id=\"board\"")).contains("value=\"e2\"");
            post("/game/select", "square=d1");
            assertThat(next(events, "sq d cap")).contains("id=\"promotion\"");
            post("/game/select", "square=d8");
            assertThat(next(events, "capture.wav")).contains("class=\"shake\"", "fx-piece b", "+9");
            assertThat(next(events, "move.wav")).doesNotContain("fx-piece"); // el rival contesta sin capturar
        }
    }

    @Test void thePgnIsShownAsTextWithoutInterpretingHtml() throws Exception {
        login("<b>ana</b>");
        post("/rooms", "");
        post("/game/exit", "");
        assertThat(get("/")).contains("Ver PGN", "value=\"partida-1\"");
        assertThat(get("/pgn?gameId=partida-1")).contains("<pre class=\"pgn\">", "&lt;b&gt;ana").doesNotContain("<b>ana");
        assertThat(get("/pgn?gameId=otra")).contains("Partida no encontrada.");
    }

    private String login(String username) throws Exception {
        return post("/login", "username=" + URLEncoder.encode(username, StandardCharsets.UTF_8) + "&password=clave1234");
    }

    private String get(String path) throws Exception {
        return browser.send(request(path).build(), BodyHandlers.ofString()).body();
    }

    private String post(String path, String form) throws Exception {
        HttpRequest request = request(path).header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form)).build();
        return browser.send(request, BodyHandlers.ofString()).body();
    }

    private BufferedReader events() throws Exception {
        HttpRequest request = request("/game/events").header("Accept", "text/event-stream").build();
        return new BufferedReader(new InputStreamReader(
                browser.send(request, BodyHandlers.ofInputStream()).body(), StandardCharsets.UTF_8));
    }

    /** El siguiente mensaje que contenga ese texto. Cada mensaje termina con una línea en blanco. */
    private static String next(BufferedReader events, String text) throws IOException {
        StringBuilder message = new StringBuilder();
        for (String line = events.readLine(); line != null; line = events.readLine()) {
            if (!line.isEmpty()) message.append(line);
            else if (message.indexOf(text) >= 0) return message.toString();
            else message.setLength(0);
        }
        throw new AssertionError("No ha llegado: " + text);
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + server.port() + path));
    }
}
