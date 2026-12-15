package software.ulpgc.frontend.infrastructure.http;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import software.ulpgc.frontend.architecture.exception.BackendException;
import software.ulpgc.frontend.architecture.exception.NotFoundException;
import software.ulpgc.frontend.architecture.exception.UnauthorizedException;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** Minimal JSON client. Error responses become exceptions carrying the server's message. */
class RestClient {
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final String baseUrl;
    private final String userIp;
    private final HttpClient client;
    private final Gson gson = new Gson();
    private volatile String token;

    RestClient(String baseUrl, String userIp, HttpClient client) {
        this.baseUrl = baseUrl;
        this.userIp = userIp;
        this.client = client;
    }

    /** Token that identifies the following requests (null for none). */
    void useToken(String token) {
        this.token = token;
    }

    String token() {
        return token;
    }

    <T> T get(String path, Class<T> type) {
        return request("GET", path, BodyPublishers.noBody(), type);
    }

    <T> T post(String path, Object body, Class<T> type) {
        return request("POST", path, BodyPublishers.ofString(gson.toJson(body)), type);
    }

    void post(String path, Object body) {
        post(path, body, Void.class);
    }

    void delete(String path) {
        request("DELETE", path, BodyPublishers.noBody(), Void.class);
    }

    /** Prepares a text to be placed inside a path. */
    static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private <T> T request(String method, String path, BodyPublisher body, Class<T> type) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .header("X-Real-IP", userIp)
                .method(method, body);
        if (token != null) request.header("Authorization", "Bearer " + token);

        HttpResponse<String> response = send(request.build());
        if (response.statusCode() >= 400) throw errorOf(response);
        return type == Void.class ? null : gson.fromJson(response.body(), type);
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return client.send(request, BodyHandlers.ofString());
        } catch (IOException e) {
            throw new BackendException("Cannot connect to " + baseUrl + ". Is the server running?");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BackendException("Request interrupted");
        }
    }

    private BackendException errorOf(HttpResponse<String> response) {
        String message = messageOf(response);
        return switch (response.statusCode()) {
            case 401 -> new UnauthorizedException(message);
            case 404 -> new NotFoundException(message);
            default -> new BackendException(message);
        };
    }

    /** The services answer {"error": "..."}; if nginx answers, there is no JSON. */
    private String messageOf(HttpResponse<String> response) {
        try {
            JsonObject json = gson.fromJson(response.body(), JsonObject.class);
            if (json != null && json.has("error")) return json.get("error").getAsString();
        } catch (JsonParseException notJson) {
            // the generic message is used
        }
        return "HTTP error " + response.statusCode();
    }
}
