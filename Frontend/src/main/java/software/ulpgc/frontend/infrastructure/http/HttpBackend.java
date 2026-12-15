package software.ulpgc.frontend.infrastructure.http;

import software.ulpgc.frontend.architecture.model.Match;
import software.ulpgc.frontend.architecture.model.Room;
import software.ulpgc.frontend.architecture.model.User;
import software.ulpgc.frontend.architecture.ports.Accounts;
import software.ulpgc.frontend.architecture.ports.GameConnection;
import software.ulpgc.frontend.architecture.ports.GameListener;
import software.ulpgc.frontend.architecture.ports.LiveGames;
import software.ulpgc.frontend.architecture.ports.Rooms;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static software.ulpgc.frontend.infrastructure.http.RestClient.encode;

/** Adaptador real: implementa los tres puertos con la API REST y el WebSocket, siempre a través de nginx. */
public class HttpBackend implements Accounts, Rooms, LiveGames {
    private static final Map<String, String> EMPTY = Map.of();

    private record Session(String token, String userId, String username) {
    }

    private record Profile(String username) {
    }

    private record Pgn(String pgn) {
    }

    private record Joined(Match match) {
    }

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    private final String baseUrl;
    private final RestClient client;
    private volatile String token;

    /** @param userIp IP del usuario, para que nginx limite las peticiones de cada uno por separado */
    public HttpBackend(String baseUrl, String userIp) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.client = new RestClient(this.baseUrl, userIp, HTTP);
    }

    // ---------- Accounts ----------

    @Override
    public User login(String usernameOrEmail, String password) {
        useToken(null);
        Session session = client.post("/api/auth/login",
                Map.of("username", usernameOrEmail, "password", password), Session.class);
        useToken(session.token());
        return new User(session.userId(), session.username());
    }

    @Override
    public void logout() {
        client.post("/api/auth/logout", EMPTY);
        useToken(null);
    }

    @Override
    public void register(String username, String email, String password) {
        client.post("/api/users", Map.of("username", username, "email", email, "password", password));
    }

    @Override
    public void delete(String userId) {
        client.delete("/api/users/" + encode(userId));
        useToken(null);
    }

    @Override
    public void requestPasswordReset(String email) {
        client.post("/api/auth/password/forgot", Map.of("email", email));
    }

    @Override
    public void resetPassword(String code, String newPassword) {
        client.post("/api/auth/password/reset", Map.of("token", code, "password", newPassword));
    }

    @Override
    public String usernameOf(String userId) {
        return client.get("/api/users/" + encode(userId), Profile.class).username();
    }

    private void useToken(String token) {
        this.token = token;
        client.useToken(token);
    }

    // ---------- Rooms ----------

    @Override
    public Room open() {
        return client.post("/api/matches/rooms", EMPTY, Room.class);
    }

    @Override
    public Room find(String code) {
        return client.get("/api/matches/rooms/" + encode(code), Room.class);
    }

    @Override
    public Match join(String code) {
        return client.post("/api/matches/rooms/" + encode(code) + "/join", EMPTY, Joined.class).match();
    }

    @Override
    public void finish(String code) {
        client.post("/api/matches/rooms/" + encode(code) + "/finish", EMPTY);
    }

    @Override
    public Match match(String matchId) {
        return client.get("/api/matches/" + encode(matchId), Match.class);
    }

    @Override
    public List<Match> matchesOf(String userId) {
        return List.of(client.get("/api/matches?playerId=" + encode(userId), Match[].class));
    }

    @Override
    public String pgnOf(String gameId, String white, String black, LocalDate date) {
        return client.get("/api/games/" + encode(gameId) + "?format=pgn&white=" + encode(white)
                + "&black=" + encode(black) + "&date=" + date, Pgn.class).pgn();
    }

    // ---------- LiveGames ----------

    @Override
    public GameConnection connect(String gameId, GameListener listener) {
        URI uri = URI.create(baseUrl.replaceFirst("^http", "ws") + "/ws/" + encode(gameId));
        return new WebSocketGameConnection(HTTP, uri, token, listener);
    }
}
