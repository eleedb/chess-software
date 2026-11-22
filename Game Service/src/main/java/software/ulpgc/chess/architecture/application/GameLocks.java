package software.ulpgc.chess.architecture.application;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Un candado por partida, compartido por todo lo que lee y escribe partidas guardadas
 * (la API REST y las partidas en vivo), para que no se pisen.
 */
public class GameLocks {
    private final Map<String, Object> locks = new ConcurrentHashMap<>();

    public Object of(String gameId) {
        return locks.computeIfAbsent(gameId, id -> new Object());
    }
}
