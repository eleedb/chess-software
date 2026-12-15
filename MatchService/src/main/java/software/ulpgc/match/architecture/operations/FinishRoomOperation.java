package software.ulpgc.match.architecture.operations;

import software.ulpgc.match.architecture.Operation;
import software.ulpgc.match.architecture.Response;
import software.ulpgc.match.architecture.model.Room;
import software.ulpgc.match.architecture.ports.RoomRepository;
import software.ulpgc.match.architecture.ports.SessionVerifier;

import java.util.Optional;

/** Closes the room (the game is over or the host cancels). Only its players can do it. */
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
        if (player.isEmpty()) return Response.error(401, "You need to log in");

        synchronized (rooms) {
            Optional<Room> room = rooms.findByCode(input.get("code"));
            if (room.isEmpty()) return Response.error(404, "Room not found");
            if (!room.get().hasPlayer(player.get())) return Response.error(403, "Only the players in the room can close it");

            Room finished = room.get().finish();
            rooms.save(finished);
            return Response.ok(finished);
        }
    }
}
