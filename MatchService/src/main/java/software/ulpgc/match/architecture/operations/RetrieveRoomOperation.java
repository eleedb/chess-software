package software.ulpgc.match.architecture.operations;

import software.ulpgc.match.architecture.Operation;
import software.ulpgc.match.architecture.Response;
import software.ulpgc.match.architecture.ports.RoomRepository;

import java.util.Locale;

public class RetrieveRoomOperation implements Operation {
    private final RoomRepository rooms;

    public RetrieveRoomOperation(RoomRepository rooms) {
        this.rooms = rooms;
    }

    @Override
    public Output execute(Input input) {
        String code = input.get("code");
        if (code == null) return Response.error(400, "Falta code");
        return rooms.findByCode(code.toUpperCase(Locale.ROOT))
                .<Output>map(r -> Response.ok(RoomView.of(r)))
                .orElseGet(() -> Response.error(404, "Sala no encontrada"));
    }
}
