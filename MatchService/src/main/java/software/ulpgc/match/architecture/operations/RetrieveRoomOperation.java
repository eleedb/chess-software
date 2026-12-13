package software.ulpgc.match.architecture.operations;

import software.ulpgc.match.architecture.Operation;
import software.ulpgc.match.architecture.Response;
import software.ulpgc.match.architecture.ports.RoomRepository;

public class RetrieveRoomOperation implements Operation {
    private final RoomRepository rooms;

    public RetrieveRoomOperation(RoomRepository rooms) {
        this.rooms = rooms;
    }

    @Override
    public Output execute(Input input) {
        return rooms.findByCode(input.get("code"))
                .<Output>map(Response::ok)
                .orElse(Response.error(404, "Sala no encontrada"));
    }
}
