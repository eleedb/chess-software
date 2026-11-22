package software.ulpgc.register.infrastructure.adapters.http;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import software.ulpgc.register.architecture.domain.exception.ServiceUnavailableException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** Cliente HTTP mínimo para que los adaptadores hablen con otros servicios en JSON. */
public class HttpJsonClient {
    public record Reply(int status, JsonObject body) {
        public boolean ok() { return status >= 200 && status < 300; }

        public String field(String name) {
            JsonElement element = body == null ? null : body.get(name);
            return element == null || element.isJsonNull() ? null : element.getAsString();
        }
    }

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final String baseUrl;
    private final Gson gson;

    public HttpJsonClient(String baseUrl, Gson gson) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.gson = gson;
    }

    public Reply get(String path, String bearerToken) {
        return send(request(path, bearerToken).GET());
    }

    public Reply post(String path, Object body) {
        return send(request(path, null).POST(json(body)));
    }

    public Reply put(String path, Object body) {
        return send(request(path, null).PUT(json(body)));
    }

    public Reply delete(String path) {
        return send(request(path, null).DELETE());
    }

    private HttpRequest.Builder request(String path, String bearerToken) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(5))
                .header("Accept", "application/json")
                .header("Content-Type", "application/json");
        if (bearerToken != null) builder.header("Authorization", "Bearer " + bearerToken);
        return builder;
    }

    private HttpRequest.BodyPublisher json(Object body) {
        return body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(gson.toJson(body), StandardCharsets.UTF_8);
    }

    private Reply send(HttpRequest.Builder builder) {
        HttpRequest request = builder.build();
        String target = request.uri().getHost() + ":" + request.uri().getPort();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return new Reply(response.statusCode(), parse(response.body()));
        } catch (IOException e) {
            throw new ServiceUnavailableException(target, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceUnavailableException(target, e);
        }
    }

    private static JsonObject parse(String body) {
        if (body == null || body.isBlank()) return null;
        try {
            JsonElement element = JsonParser.parseString(body);
            return element.isJsonObject() ? element.getAsJsonObject() : null;
        } catch (RuntimeException e) {
            return null;
        }
    }
}
