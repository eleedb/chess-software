package software.ulpgc.frontend.infrastructure.mock;

import software.ulpgc.frontend.architecture.exception.NotFoundException;
import software.ulpgc.frontend.architecture.model.Match;
import software.ulpgc.frontend.architecture.model.Room;
import software.ulpgc.frontend.architecture.model.User;
import software.ulpgc.frontend.architecture.ports.Accounts;
import software.ulpgc.frontend.architecture.ports.GameConnection;
import software.ulpgc.frontend.architecture.ports.GameListener;
import software.ulpgc.frontend.architecture.ports.LiveGames;
import software.ulpgc.frontend.architecture.ports.Rooms;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Test adapter: the three ports in memory, with no network or services. Accepts any username and password,
 * and every room has an automatic rival. It does not apply the rules of chess: see {@link MockGame}.
 */
public class MockBackend implements Accounts, Rooms, LiveGames {
    private static final String ME = "yo", RIVAL = "rival";

    private final Map<String, Room> rooms = new ConcurrentHashMap<>();
    private final Map<String, Match> matches = new ConcurrentHashMap<>();
    private final long rivalDelay;
    private volatile String username = "Guest";

    /** @param rivalDelay milliseconds the rival takes to reply; with 0 it replies immediately */
    public MockBackend(long rivalDelay) {
        this.rivalDelay = rivalDelay;
    }

    @Override
    public User login(String usernameOrEmail, String password) {
        username = usernameOrEmail;
        return new User(ME, username);
    }

    @Override public void logout() {}
    @Override public void register(String username, String email, String password) {}
    @Override public void delete(String userId) {}
    @Override public void requestPasswordReset(String email) {}
    @Override public void resetPassword(String code, String newPassword) {}

    @Override
    public String usernameOf(String userId) {
        return userId.equals(ME) ? username : "Mock rival";
    }

    @Override
    public Room open() {
        Room room = new Room("MOCK", Room.Status.WAITING, null);
        rooms.put(room.code(), room);
        return room;
    }

    /** The rival joins the room the first time it is looked up. */
    @Override
    public Room find(String code) {
        Room room = rooms.get(code);
        if (room == null) throw new NotFoundException("Room not found");
        if (room.status() == Room.Status.WAITING) return play(code, newMatch(ME, RIVAL));
        return room;
    }

    @Override
    public Match join(String code) {
        Match match = newMatch(RIVAL, ME);
        play(code, match);
        return match;
    }

    @Override
    public void finish(String code) {
        rooms.computeIfPresent(code, (c, room) -> new Room(c, Room.Status.FINISHED, room.matchId()));
    }

    @Override
    public Match match(String matchId) {
        return matches.get(matchId);
    }

    @Override
    public List<Match> matchesOf(String userId) {
        return List.copyOf(matches.values());
    }

    /** In this adapter the game has the same id as the Match, and starts over each time it is opened. */
    @Override
    public GameConnection connect(String gameId, GameListener listener) {
        Match match = matches.get(gameId);
        MockGame game = new MockGame(match, match.sideOf(ME), rivalDelay, listener);
        game.start();
        return game;
    }

    /** Mock games are not saved: the PGN has the details, but no moves. */
    @Override
    public String pgnOf(String gameId, String white, String black, LocalDate date) {
        return "[Date \"%s\"]\n[White \"%s\"]\n[Black \"%s\"]\n[Result \"*\"]\n\n*\n"
                .formatted(date.toString().replace('-', '.'), white, black);
    }

    private Room play(String code, Match match) {
        Room room = new Room(code, Room.Status.PLAYING, match.id());
        rooms.put(code, room);
        return room;
    }

    private Match newMatch(String white, String black) {
        String id = "game-" + (matches.size() + 1);
        Match match = new Match(id, white, black, id, Instant.now().toString());
        matches.put(id, match);
        return match;
    }
}
