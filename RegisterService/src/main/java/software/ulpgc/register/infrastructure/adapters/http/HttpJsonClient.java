package software.ulpgc.register.infrastructure.adapters.http;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import software.ulpgc.register.architecture.domain.exception.ServiceUnavailableException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Cliente HTTP con el que los adaptadores llaman a otros servicios. */
public class HttpJsonClient {
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    public record Reply(int status, JsonObject body) {
        public boolean ok() { return status >= 200 && status < 300; }

        public String field(String name) { return body.get(name).getAsString(); }
    }

    private final HttpClient http = HttpClient.newHttpClient();
    private final String baseUrl;
    private final Gson gson;

    public HttpJsonClient(String baseUrl, Gson gson) {
        this.baseUrl = baseUrl;
        this.gson = gson;
    }

    public Reply get(String path) {
        return send(request(path).GET());
    }

    public Reply get(String path, String bearerToken) {
        return send(request(path).header("Authorization", "Bearer " + bearerToken).GET());
    }

    public Reply post(String path, Object body) {
        return send(request(path).POST(BodyPublishers.ofString(gson.toJson(body))));
    }

    public Reply put(String path) {
        return send(request(path).PUT(BodyPublishers.noBody()));
    }

    public Reply delete(String path) {
        return send(request(path).DELETE());
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(TIMEOUT)
                .header("Content-Type", "application/json");
    }

    private Reply send(HttpRequest.Builder request) {
        try {
            HttpResponse<String> response = http.send(request.build(), BodyHandlers.ofString());
            String body = response.body();
            JsonObject json = body.startsWith("{") ? JsonParser.parseString(body).getAsJsonObject() : new JsonObject();
            return new Reply(response.statusCode(), json);
        } catch (IOException | InterruptedException e) {
            throw new ServiceUnavailableException(baseUrl);
        }
    }
}
