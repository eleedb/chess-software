package software.ulpgc.chess.architecture.domain.live;

import software.ulpgc.chess.architecture.domain.model.Color;
import software.ulpgc.chess.architecture.domain.model.Game;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.MoveAction;

import java.util.ArrayList;
import java.util.List;

/**
 * Lo que se guarda de una partida: sus jugadas en notación UCI y, si terminó por rendición, abandono o tiempo,
 * el motivo y el ganador. Todo lo demás se obtiene volviendo a jugar las jugadas.
 */
public record StoredGame(String id, List<String> moves, EndReason endReason, Color winner) {

    public static StoredGame empty(String id) {
        return new StoredGame(id, List.of(), null, null);
    }

    /** True si la partida se cerró por rendición, abandono o tiempo. */
    public boolean endedOffBoard() {
        return endReason != null;
    }

    /** Vuelve a jugar las jugadas guardadas. */
    public Game replay() {
        Game game = new Game();
        for (String uci : moves) game = new MoveAction(game).execute(Move.fromUci(uci));
        return game;
    }

    public StoredGame withMove(Move move) {
        List<String> updated = new ArrayList<>(moves);
        updated.add(move.toUci());
        return new StoredGame(id, updated, endReason, winner);
    }
}
