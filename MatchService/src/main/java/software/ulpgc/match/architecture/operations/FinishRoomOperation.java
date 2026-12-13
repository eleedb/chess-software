package software.ulpgc.match.architecture.operations;

import software.ulpgc.match.architecture.Operation;
import software.ulpgc.match.architecture.Response;
import software.ulpgc.match.architecture.model.Room;
import software.ulpgc.match.architecture.ports.RoomRepository;
import software.ulpgc.match.architecture.ports.SessionVerifier;

import java.util.Optional;

/** Cierra la sala (la partida ha terminado o el anfitrión cancela). Solo pueden hacerlo sus jugadores. */
public class FinishRoomOperation implements Operation {
    private final RoomRepository rooms;
    private final SessionVerifier sessions;

    public FinishRoomOperation(RoomRepository rooms, SessionVerifier sessions) {
        this.rooms = rooms;
        this.sessions = sessions;
    }

    @Override
    public Output execute(Input input) {
        Optional<String> player = sessions.userIdOf(input.get(Input.SESSION_TOKEN));
        if (player.isEmpty()) return Response.error(401, "Necesitas iniciar sesión");

        synchronized (rooms) {
            Optional<Room> room = rooms.findByCode(input.get("code"));
            if (room.isEmpty()) return Response.error(404, "Sala no encontrada");
            if (!room.get().hasPlayer(player.get())) return Response.error(403, "Solo los jugadores de la sala pueden cerrarla");

            Room finished = room.get().finish();
            rooms.save(finished);
            return Response.ok(finished);
        }
    }
}
