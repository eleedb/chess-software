package software.ulpgc.chess.infrastructure.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** Cliente HTTP del GameService. Las rutas coinciden con las que registra infrastructure.Main. */
public class GameServiceClient {
    public record Reply(int status, String body) {
        public boolean ok() { return status >= 200 && status < 300; }
    }

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final String baseUrl;

    public GameServiceClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    /** POST /api/games  ->  devuelve el id de la nueva partida */
    public String create() throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/games"))
                .timeout(Duration.ofSeconds(10))
                .POST(BodyPublishers.noBody())
                .build();
        Reply reply = send(request);
        if (!reply.ok()) throw new IOException("Error " + reply.status() + ": " + reply.body());
        JsonObject json = JsonParser.parseString(reply.body()).getAsJsonObject();
        return json.get("id").getAsString();
    }

    /** GET /api/games/{id} */
    public Reply retrieve(String id) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/games/" + enc(id)))
                .timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json")
                .GET()
                .build();
        return send(request);
    }

    /** POST /api/games/{id}/moves?from=e2&to=e4[&promotion=q] */
    public Reply move(String id, String from, String to, String promotion) throws IOException, InterruptedException {
        String params = "from=" + enc(from) + "&to=" + enc(to)
                + (promotion == null || promotion.isBlank() ? "" : "&promotion=" + enc(promotion));
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/games/" + enc(id) + "/moves?" + params))
                .timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json")
                .POST(BodyPublishers.noBody())
                .build();
        return send(request);
    }

    private Reply send(HttpRequest request) throws IOException, InterruptedException {
        HttpResponse<String> response = http.send(request, BodyHandlers.ofString(StandardCharsets.UTF_8));
        return new Reply(response.statusCode(), response.body());
    }

    private static String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
