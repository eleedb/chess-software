package software.ulpgc.frontend.infrastructure.http;

import software.ulpgc.frontend.architecture.model.Match;
import software.ulpgc.frontend.architecture.model.Room;
import software.ulpgc.frontend.architecture.ports.Rooms;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static software.ulpgc.frontend.infrastructure.http.RestClient.encode;

/** Rooms and recorded games through the REST API. */
class HttpRooms implements Rooms {
    private static final Map<String, String> EMPTY = Map.of();

    private record Joined(Match match) {
    }

    private record Pgn(String pgn) {
    }

    private final RestClient client;

    HttpRooms(RestClient client) {
        this.client = client;
    }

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
}
