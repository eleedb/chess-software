package software.ulpgc.match.architecture.operations;

import software.ulpgc.match.architecture.model.Room;

import java.util.LinkedHashMap;
import java.util.Map;

/** Representación de una sala en las respuestas. */
final class RoomView {
    private RoomView() {}

    static Map<String, Object> of(Room room) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("code", room.code());
        view.put("hostPlayerId", room.hostPlayerId());
        view.put("guestPlayerId", room.guestPlayerId());
        view.put("status", room.status().name());
        view.put("matchId", room.matchId());
        view.put("createdAt", room.createdAt().toString());
        return view;
    }
}
