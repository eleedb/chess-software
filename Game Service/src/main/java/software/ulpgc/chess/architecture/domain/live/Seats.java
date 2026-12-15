package software.ulpgc.chess.architecture.domain.live;

import software.ulpgc.chess.architecture.domain.model.Color;

import java.util.*;

/** Who is connected as each color and who is watching. Each participant is a connection. */
public class Seats {
    private final Map<Color, String> players = new EnumMap<>(Color.class);
    private final Set<String> spectators = new LinkedHashSet<>();

    /** Takes the color. Returns false if another connection already holds it. */
    public boolean take(Color color, String participantId) {
        return players.putIfAbsent(color, participantId) == null || players.get(color).equals(participantId);
    }

    public void watch(String participantId) {
        spectators.add(participantId);
    }

    public Optional<Color> colorOf(String participantId) {
        return players.keySet().stream().filter(color -> players.get(color).equals(participantId)).findFirst();
    }

    /** Removes the participant. Returns the color they held, if they were a player. */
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
