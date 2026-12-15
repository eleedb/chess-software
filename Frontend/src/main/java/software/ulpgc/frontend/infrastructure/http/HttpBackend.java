package software.ulpgc.frontend.infrastructure.http;

import software.ulpgc.frontend.architecture.ports.Accounts;
import software.ulpgc.frontend.architecture.ports.GameConnection;
import software.ulpgc.frontend.architecture.ports.GameListener;
import software.ulpgc.frontend.architecture.ports.LiveGames;
import software.ulpgc.frontend.architecture.ports.Rooms;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;

import static software.ulpgc.frontend.infrastructure.http.RestClient.encode;

/**
 * Real adapter, always through nginx: live games over WebSocket, and accounts and rooms with the REST API.
 * The three share one client, so after logging in they all use the same token.
 */
public class HttpBackend implements LiveGames {
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    private final String baseUrl;
    private final RestClient client;
    private final Accounts accounts;
    private final Rooms rooms;

    /** @param userIp the user's IP, so that nginx limits each user's requests separately */
    public HttpBackend(String baseUrl, String userIp) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.client = new RestClient(this.baseUrl, userIp, HTTP);
        this.accounts = new HttpAccounts(client);
        this.rooms = new HttpRooms(client);
    }

    public Accounts accounts() { return accounts; }
    public Rooms rooms() { return rooms; }

    @Override
    public GameConnection connect(String gameId, GameListener listener) {
        URI uri = URI.create(baseUrl.replaceFirst("^http", "ws") + "/ws/" + encode(gameId));
        return new WebSocketGameConnection(HTTP, uri, client.token(), listener);
    }
}
