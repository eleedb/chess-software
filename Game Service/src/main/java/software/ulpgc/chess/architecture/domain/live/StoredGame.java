package software.ulpgc.chess.architecture.domain.live;

import software.ulpgc.chess.architecture.domain.model.Color;
import software.ulpgc.chess.architecture.domain.model.Game;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.MoveAction;

import java.util.ArrayList;
import java.util.List;

/**
 * What is stored about a game: its moves in UCI notation and, if it ended by resignation, abandonment or timeout,
 * the reason and the winner. Everything else is obtained by replaying the moves.
 */
public record StoredGame(String id, List<String> moves, EndReason endReason, Color winner) {

    public static StoredGame empty(String id) {
        return new StoredGame(id, List.of(), null, null);
    }

    /** True if the game ended by resignation, abandonment or timeout. */
    public boolean endedOffBoard() {
        return endReason != null;
    }

    /** Replays the stored moves. */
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
