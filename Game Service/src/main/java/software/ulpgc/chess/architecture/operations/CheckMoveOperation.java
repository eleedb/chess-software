package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.Response;
import software.ulpgc.chess.architecture.domain.MoveAction;
import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.live.StoredGame;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.ports.GameRepository;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** GET /api/games/{id}/moves/check: tells whether a move is legal in the stored game. It never saves it. */
public class CheckMoveOperation implements Operation {
    private final GameRepository games;

    public CheckMoveOperation(GameRepository games) {
        this.games = games;
    }

    @Override
    public Output execute(Input input) {
        String from = input.get("from"), to = input.get("to"), promotion = input.get("promotion");
        if (from == null || to == null) return Response.error(400, "Missing from or to");
        try {
            String id = UUID.fromString(input.get("id")).toString();
            Move move = Move.fromUci(from + to + (promotion == null ? "" : promotion));
            Optional<StoredGame> stored = games.load(id);
            if (stored.isEmpty()) return Response.error(404, "Game not found.");
            return Response.ok(Map.of("legal", isLegal(stored.get(), move)));
        } catch (IllegalArgumentException e) {
            return Response.error(400, e.getMessage());
        }
    }

    /** Uses MoveAction, as a real move does: the game is immutable, so trying the move does not change it. */
    private static boolean isLegal(StoredGame stored, Move move) {
        if (stored.endedOffBoard()) return false;
        try {
            new MoveAction(stored.replay()).execute(move);
            return true;
        } catch (InvalidMoveException e) {
            return false;
        }
    }
}
