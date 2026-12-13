package software.ulpgc.chess.architecture.domain.live;

import software.ulpgc.chess.architecture.domain.model.Color;

import java.util.List;

/**
 * Lo que se guarda de una partida: sus jugadas en notación UCI y, si terminó por rendición, abandono o tiempo,
 * el motivo y el ganador. Todo lo demás se obtiene volviendo a jugar las jugadas.
 */
public record StoredGame(String id, List<String> moves, EndReason endReason, Color winner) {

    public static StoredGame empty(String id) {
        return new StoredGame(id, List.of(), null, null);
    }
}
