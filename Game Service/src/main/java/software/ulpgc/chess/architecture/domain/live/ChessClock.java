package software.ulpgc.chess.architecture.domain.live;

import software.ulpgc.chess.architecture.domain.model.Color;

import java.util.EnumMap;
import java.util.Map;

/** Segundos que le quedan a cada bando. */
public class ChessClock {
    private final Map<Color, Integer> secondsLeft = new EnumMap<>(Color.class);

    public ChessClock(int secondsPerPlayer) {
        for (Color color : Color.values()) secondsLeft.put(color, secondsPerPlayer);
    }

    /** Resta un segundo al bando indicado. Devuelve true si se le ha acabado el tiempo. */
    public boolean tick(Color color) {
        secondsLeft.put(color, secondsLeft.get(color) - 1);
        return secondsLeft.get(color) == 0;
    }

    public int secondsLeft(Color color) {
        return secondsLeft.get(color);
    }
}
