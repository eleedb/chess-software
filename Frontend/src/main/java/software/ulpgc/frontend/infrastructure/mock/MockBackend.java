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
 * Adaptador de prueba: los tres puertos en memoria, sin red ni servicios. Acepta cualquier usuario y contraseña,
 * y en todas las salas hay un rival automático. No aplica las reglas del ajedrez: ver {@link MockGame}.
 */
public class MockBackend implements Accounts, Rooms, LiveGames {
    private static final String ME = "yo", RIVAL = "rival";

    private final Map<String, Room> rooms = new ConcurrentHashMap<>();
    private final Map<String, Match> matches = new ConcurrentHashMap<>();
    private final long rivalDelay;
    private volatile String username = "Invitado";

    /** @param rivalDelay milisegundos que tarda el rival en contestar; con 0 contesta al momento */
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
        return userId.equals(ME) ? username : "Rival de prueba";
    }

    @Override
    public Room open() {
        Room room = new Room("MOCK", Room.Status.WAITING, null);
        rooms.put(room.code(), room);
        return room;
    }

    /** El rival entra en la sala la primera vez que se pregunta por ella. */
    @Override
    public Room find(String code) {
        Room room = rooms.get(code);
        if (room == null) throw new NotFoundException("Sala no encontrada");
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

    /** En este adaptador la partida tiene el mismo id que el Match, y empieza de nuevo cada vez que se abre. */
    @Override
    public GameConnection connect(String gameId, GameListener listener) {
        Match match = matches.get(gameId);
        MockGame game = new MockGame(match, match.sideOf(ME), rivalDelay, listener);
        game.start();
        return game;
    }

    /** Las partidas de prueba no se guardan: el PGN lleva los datos, pero ninguna jugada. */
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
        String id = "partida-" + (matches.size() + 1);
        Match match = new Match(id, white, black, id, Instant.now().toString());
        matches.put(id, match);
        return match;
    }
}
