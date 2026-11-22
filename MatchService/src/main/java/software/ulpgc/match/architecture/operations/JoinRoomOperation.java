package software.ulpgc.match.architecture.operations;

import software.ulpgc.match.architecture.Operation;
import software.ulpgc.match.architecture.Response;
import software.ulpgc.match.architecture.domain.exception.InvalidMatchException;
import software.ulpgc.match.architecture.domain.exception.PlayerNotEligibleException;
import software.ulpgc.match.architecture.domain.exception.RoomFullException;
import software.ulpgc.match.architecture.domain.exception.ServiceUnavailableException;
import software.ulpgc.match.architecture.domain.service.MatchMaker;
import software.ulpgc.match.architecture.model.Match;
import software.ulpgc.match.architecture.model.Room;
import software.ulpgc.match.architecture.ports.RoomRepository;
import software.ulpgc.match.architecture.ports.SessionVerifier;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * El usuario con sesión se une a una sala como invitado: se crea el Match (anfitrión blancas, invitado negras),
 * con su partida en GameService, y la sala pasa a PLAYING.
 */
public class JoinRoomOperation implements Operation {
    private final RoomRepository rooms;
    private final MatchMaker matchMaker;
    private final SessionVerifier sessions;
    // Evita que dos invitados que se unen a la vez creen dos partidas para la misma sala
    private final Map<String, Object> locks = new ConcurrentHashMap<>();

    public JoinRoomOperation(RoomRepository rooms, MatchMaker matchMaker, SessionVerifier sessions) {
        this.rooms = rooms;
        this.matchMaker = matchMaker;
        this.sessions = sessions;
    }

    @Override
    public Output execute(Input input) {
        String code = input.get("code");
        if (code == null) return Response.error(400, "Falta code");
        code = code.toUpperCase(Locale.ROOT);

        try {
            Optional<String> guest = SessionUser.of(input, sessions);
            if (guest.isEmpty()) return Response.error(401, "Necesitas iniciar sesión");

            synchronized (locks.computeIfAbsent(code, k -> new Object())) {
                Optional<Room> found = rooms.findByCode(code);
                if (found.isEmpty()) return Response.error(404, "Sala no encontrada");
                Room room = found.get();
                room.checkCanBeJoinedBy(guest.get());

                Match match = matchMaker.create(room.hostPlayerId(), guest.get());
                Room playing = room.joinPlayer(guest.get(), match.id());
                if (!rooms.replace(room, playing)) return Response.error(409, "La sala ha cambiado, vuelve a intentarlo");
                return Response.ok(Map.of("room", RoomView.of(playing), "match", MatchView.of(match)));
            }
        } catch (RoomFullException e) {
            return Response.error(409, e.getMessage());
        } catch (InvalidMatchException e) {
            return Response.error(400, e.getMessage());
        } catch (PlayerNotEligibleException e) {
            return Response.error(404, e.getMessage());
        } catch (ServiceUnavailableException e) {
            return Response.error(503, "No se pudo crear la partida, inténtalo más tarde");
        }
    }
}
