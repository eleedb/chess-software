package software.ulpgc.chess.architecture.model.live;

import software.ulpgc.chess.architecture.model.Color;

import java.util.*;

/**
 * Quién está conectado en cada color y quién mira la partida. Los participantes se identifican con un id
 * opaco (la infraestructura usa el id de la conexión WebSocket).
 */
public class Seats {
    private final Map<Color, String> players = new EnumMap<>(Color.class);
    private final Set<String> spectators = new LinkedHashSet<>();

    /** Ocupa el color indicado. Devuelve false si ya lo ocupa otra conexión. */
    public boolean take(Color color, String participantId) {
        String current = players.get(color);
        if (current != null && !current.equals(participantId)) return false;
        players.put(color, participantId);
        return true;
    }

    public void watch(String participantId) {
        spectators.add(participantId);
    }

    public Optional<Color> colorOf(String participantId) {
        return players.entrySet().stream()
                .filter(e -> e.getValue().equals(participantId))
                .map(Map.Entry::getKey)
                .findFirst();
    }

    /** Quita al participante (jugador o espectador). Devuelve el color que ocupaba, si jugaba. */
    public Optional<Color> remove(String participantId) {
        spectators.remove(participantId);
        Optional<Color> color = colorOf(participantId);
        color.ifPresent(players::remove);
        return color;
    }

    public boolean bothPlayersSeated() {
        return players.size() == Color.values().length;
    }

    public boolean isEmpty() {
        return players.isEmpty() && spectators.isEmpty();
    }

    public Collection<String> participants() {
        List<String> all = new ArrayList<>(players.values());
        all.addAll(spectators);
        return all;
    }
}
