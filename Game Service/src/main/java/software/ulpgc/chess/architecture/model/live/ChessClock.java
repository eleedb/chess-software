package software.ulpgc.chess.architecture.model.live;

import software.ulpgc.chess.architecture.model.Color;

import java.util.EnumMap;
import java.util.Map;

/** Reloj de ajedrez: tiempo restante de cada bando, en segundos. */
public class ChessClock {
    private final Map<Color, Integer> remaining = new EnumMap<>(Color.class);

    public ChessClock(int secondsPerPlayer) {
        for (Color color : Color.values()) remaining.put(color, secondsPerPlayer);
    }

    /** Descuenta un segundo al bando indicado. Devuelve true si se le ha agotado el tiempo. */
    public boolean tick(Color side) {
        int left = Math.max(0, remaining.get(side) - 1);
        remaining.put(side, left);
        return left == 0;
    }

    public int secondsLeft(Color side) {
        return remaining.get(side);
    }
}
