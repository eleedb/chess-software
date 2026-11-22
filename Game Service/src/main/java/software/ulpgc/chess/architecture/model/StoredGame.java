package software.ulpgc.chess.architecture.model;

import software.ulpgc.chess.architecture.model.live.EndReason;

import java.util.ArrayList;
import java.util.List;

/**
 * Lo que se guarda de una partida: sus jugadas en UCI y, si terminó por algo ajeno al tablero
 * (rendición, abandono o tiempo), el motivo y el ganador. El resto del estado se obtiene con {@link #replay()}.
 */
public record StoredGame(String id, List<String> moves, EndReason endReason, Color winner) {
    public StoredGame { moves = List.copyOf(moves); }

    public StoredGame(String id, List<String> moves) {
        this(id, moves, null, null);
    }

    public StoredGame withMove(String uci) {
        List<String> updated = new ArrayList<>(moves);
        updated.add(uci);
        return new StoredGame(id, updated, endReason, winner);
    }

    /** True si la partida se cerró por rendición, abandono o tiempo. */
    public boolean endedOffBoard() {
        return endReason != null;
    }

    public Game replay() {
        Game game = new Game(Board.initial(), State.initial());
        for (String uci : moves) game.makeMove(Move.fromUci(uci, game.getCurrentTurn()));
        return game;
    }
}
