package software.ulpgc.match.architecture.operations;

import software.ulpgc.match.architecture.Operation;
import software.ulpgc.match.architecture.Response;
import software.ulpgc.match.architecture.domain.exception.ServiceUnavailableException;
import software.ulpgc.match.architecture.model.Room;
import software.ulpgc.match.architecture.ports.RoomRepository;
import software.ulpgc.match.architecture.ports.SessionVerifier;

import java.util.Locale;
import java.util.Optional;

/** Cierra la sala (partida terminada o el anfitrión cancela). Solo pueden hacerlo sus jugadores, con su sesión. */
public class FinishRoomOperation implements Operation {
    private static final int MAX_ATTEMPTS = 3;
    private final RoomRepository rooms;
    private final SessionVerifier sessions;

    public FinishRoomOperation(RoomRepository rooms, SessionVerifier sessions) {
        this.rooms = rooms;
        this.sessions = sessions;
    }

    @Override
    public Output execute(Input input) {
        String code = input.get("code");
        if (code == null) return Response.error(400, "Falta code");
        code = code.toUpperCase(Locale.ROOT);

        Optional<String> player;
        try {
            player = SessionUser.of(input, sessions);
        } catch (ServiceUnavailableException e) {
            return Response.error(503, "No se pudo comprobar la sesión, inténtalo más tarde");
        }
        if (player.isEmpty()) return Response.error(401, "Necesitas iniciar sesión");

        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            Optional<Room> found = rooms.findByCode(code);
            if (found.isEmpty()) return Response.error(404, "Sala no encontrada");
            Room room = found.get();
            if (!room.hasPlayer(player.get())) return Response.error(403, "Solo los jugadores de la sala pueden cerrarla");

            Room finished = room.finishGame();
            if (rooms.replace(room, finished)) return Response.ok(RoomView.of(finished));
        }
        return Response.error(409, "La sala está cambiando, vuelve a intentarlo");
    }
}
