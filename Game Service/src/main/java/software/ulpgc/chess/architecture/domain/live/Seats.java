package software.ulpgc.chess.architecture.domain.live;

import software.ulpgc.chess.architecture.domain.model.Color;

import java.util.*;

/** Quién está conectado en cada color y quién está mirando. Cada participante es una conexión. */
public class Seats {
    private final Map<Color, String> players = new EnumMap<>(Color.class);
    private final Set<String> spectators = new LinkedHashSet<>();

    /** Ocupa el color. Devuelve false si ya lo ocupa otra conexión. */
    public boolean take(Color color, String participantId) {
        return players.putIfAbsent(color, participantId) == null || players.get(color).equals(participantId);
    }

    public void watch(String participantId) {
        spectators.add(participantId);
    }

    public Optional<Color> colorOf(String participantId) {
        return players.keySet().stream().filter(color -> players.get(color).equals(participantId)).findFirst();
    }

    /** Quita al participante. Devuelve el color que ocupaba, si era jugador. */
    public Optional<Color> remove(String participantId) {
        spectators.remove(participantId);
        Optional<Color> color = colorOf(participantId);
        color.ifPresent(players::remove);
        return color;
    }

    public boolean bothPlayersSeated() {
        return players.size() == 2;
    }

    public boolean isEmpty() {
        return players.isEmpty() && spectators.isEmpty();
    }

    public List<String> participants() {
        List<String> all = new ArrayList<>(players.values());
        all.addAll(spectators);
        return all;
    }
}
