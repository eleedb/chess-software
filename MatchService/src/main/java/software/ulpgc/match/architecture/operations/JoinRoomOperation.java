package software.ulpgc.match.architecture.operations;

import software.ulpgc.match.architecture.Operation;
import software.ulpgc.match.architecture.Response;
import software.ulpgc.match.architecture.model.Match;
import software.ulpgc.match.architecture.model.Room;
import software.ulpgc.match.architecture.ports.*;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The user joins a room as a guest: both become players (PlayerService),
 * the game is created (GameService), the Match is saved and the room becomes PLAYING.
 */
public class JoinRoomOperation implements Operation {
    private final RoomRepository rooms;
    private final MatchRepository matches;
    private final PlayerGateway players;
    private final GameGateway games;
    private final SessionVerifier sessions;

    public JoinRoomOperation(RoomRepository rooms, MatchRepository matches, PlayerGateway players,
                             GameGateway games, SessionVerifier sessions) {
        this.rooms = rooms;
        this.matches = matches;
        this.players = players;
        this.games = games;
        this.sessions = sessions;
    }

    @Override
    public Output execute(Input input) {
        Optional<String> guest = sessions.userIdOf(input.get(Input.SESSION_TOKEN));
        if (guest.isEmpty()) return Response.error(401, "You need to log in");

        synchronized (rooms) { // if two guests join at the same time, only one succeeds
            Optional<Room> room = rooms.findByCode(input.get("code"));
            if (room.isEmpty()) return Response.error(404, "Room not found");
            if (!room.get().isWaiting()) return Response.error(409, "The room is already full or has finished");
            if (room.get().hasPlayer(guest.get())) return Response.error(400, "You cannot join your own room");

            Match match = startMatch(room.get().hostPlayerId(), guest.get());
            Room playing = room.get().join(guest.get(), match.id());
            rooms.save(playing);
            return Response.ok(Map.of("room", playing, "match", match));
        }
    }

    private Match startMatch(String whitePlayerId, String blackPlayerId) {
        players.ensurePlayer(whitePlayerId);
        players.ensurePlayer(blackPlayerId);
        Match match = new Match(UUID.randomUUID().toString(), whitePlayerId, blackPlayerId, games.createGame(), Instant.now());
        matches.save(match);
        return match;
    }
}
