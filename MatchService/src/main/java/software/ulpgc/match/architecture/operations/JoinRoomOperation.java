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
 * El usuario se une a una sala como invitado: los dos pasan a ser jugadores (PlayerService),
 * se crea la partida (GameService), se guarda el Match y la sala pasa a PLAYING.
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
        if (guest.isEmpty()) return Response.error(401, "Necesitas iniciar sesión");

        synchronized (rooms) { // si dos invitados se unen a la vez, solo uno lo consigue
            Optional<Room> room = rooms.findByCode(input.get("code"));
            if (room.isEmpty()) return Response.error(404, "Sala no encontrada");
            if (!room.get().isWaiting()) return Response.error(409, "La sala ya está llena o ha finalizado");
            if (room.get().hasPlayer(guest.get())) return Response.error(400, "No puedes unirte a tu propia sala");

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
