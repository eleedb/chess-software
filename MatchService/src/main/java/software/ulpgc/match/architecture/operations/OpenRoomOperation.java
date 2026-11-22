package software.ulpgc.match.architecture.operations;

import software.ulpgc.match.architecture.Operation;
import software.ulpgc.match.architecture.Response;
import software.ulpgc.match.architecture.domain.exception.ServiceUnavailableException;
import software.ulpgc.match.architecture.model.Room;
import software.ulpgc.match.architecture.ports.RoomCodeGenerator;
import software.ulpgc.match.architecture.ports.RoomRepository;
import software.ulpgc.match.architecture.ports.SessionVerifier;

import java.time.Clock;
import java.util.Optional;

/** El usuario con sesión abre una sala (será el anfitrión, juega con blancas) y recibe el código para compartirlo. */
public class OpenRoomOperation implements Operation {
    private final RoomRepository rooms;
    private final RoomCodeGenerator codes;
    private final SessionVerifier sessions;
    private final Clock clock;

    public OpenRoomOperation(RoomRepository rooms, RoomCodeGenerator codes, SessionVerifier sessions, Clock clock) {
        this.rooms = rooms;
        this.codes = codes;
        this.sessions = sessions;
        this.clock = clock;
    }

    @Override
    public Output execute(Input input) {
        Optional<String> host;
        try {
            host = SessionUser.of(input, sessions);
        } catch (ServiceUnavailableException e) {
            return Response.error(503, "No se pudo comprobar la sesión, inténtalo más tarde");
        }
        if (host.isEmpty()) return Response.error(401, "Necesitas iniciar sesión");

        Room room;
        do {
            room = Room.open(codes.next(), host.get(), clock.instant());
        } while (!rooms.addIfAbsent(room));
        return Response.created(RoomView.of(room));
    }
}
