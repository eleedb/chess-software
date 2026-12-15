package software.ulpgc.chess.architecture.domain.live;

import software.ulpgc.chess.architecture.domain.model.Color;

import java.util.EnumMap;
import java.util.Map;

/** Seconds each side has left. */
public class ChessClock {
    private final Map<Color, Integer> secondsLeft = new EnumMap<>(Color.class);

    public ChessClock(int secondsPerPlayer) {
        for (Color color : Color.values()) secondsLeft.put(color, secondsPerPlayer);
    }

    /** Subtracts one second from the given side. Returns true if its time has run out. */
    public boolean tick(Color color) {
        secondsLeft.put(color, secondsLeft.get(color) - 1);
        return secondsLeft.get(color) == 0;
    }

    public int secondsLeft(Color color) {
        return secondsLeft.get(color);
    }
}
