package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.Response;
import software.ulpgc.chess.architecture.application.LiveGameService;
import software.ulpgc.chess.architecture.domain.exception.GameInPlayException;
import software.ulpgc.chess.architecture.domain.exception.GameNotFoundException;
import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.model.Move;

import java.util.UUID;

/**
 * POST /api/games/{id}/moves: adds a move to a stored game (API use, with no clock or session).
 * It always validates before saving, even if {@link CheckMoveOperation} was called first: the game may have changed.
 */
public class AddMoveOperation implements Operation {
    private final LiveGameService liveGames;

    public AddMoveOperation(LiveGameService liveGames) {
        this.liveGames = liveGames;
    }

    @Override
    public Output execute(Input input) {
        String from = input.get("from"), to = input.get("to"), promotion = input.get("promotion");
        if (from == null || to == null) return Response.error(400, "Missing from or to");
        try {
            String id = UUID.fromString(input.get("id")).toString();
            Move move = Move.fromUci(from + to + (promotion == null ? "" : promotion));
            return Response.ok(liveGames.playStored(id, move));
        } catch (GameNotFoundException e) {
            return Response.error(404, e.getMessage());
        } catch (GameInPlayException e) {
            return Response.error(409, e.getMessage());
        } catch (InvalidMoveException | IllegalArgumentException e) {
            return Response.error(400, e.getMessage());
        }
    }
}
