package software.ulpgc.match.architecture.operations;

import software.ulpgc.match.architecture.Operation;
import software.ulpgc.match.architecture.Response;
import software.ulpgc.match.architecture.model.Room;
import software.ulpgc.match.architecture.ports.RoomRepository;
import software.ulpgc.match.architecture.ports.SessionVerifier;

import java.util.Optional;

/** The user opens a room (becoming the host) and receives the code to share. */
public class OpenRoomOperation implements Operation {
    private final RoomRepository rooms;
    private final SessionVerifier sessions;

    public OpenRoomOperation(RoomRepository rooms, SessionVerifier sessions) {
        this.rooms = rooms;
        this.sessions = sessions;
    }

    @Override
    public Output execute(Input input) {
        Optional<String> host = sessions.userIdOf(input.get(Input.SESSION_TOKEN));
        if (host.isEmpty()) return Response.error(401, "You need to log in");

        Room room;
        do {
            room = Room.open(host.get());
        } while (!rooms.add(room)); // if the code already existed, another one is generated
        return Response.created(room);
    }
}
