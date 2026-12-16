package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.Response;
import software.ulpgc.chess.architecture.application.LiveGameService;
import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.model.PieceType;
import software.ulpgc.chess.architecture.domain.model.Square;

import java.util.Map;

/**
 * Makes a move in a live game: first it verifies that the move is valid and then it plays it.
 * Input: id (of the game), participant (who is connected), from, to and, optionally, promotion.
 */
public class AddMoveOperation implements Operation {
    private final LiveGameService liveGames;

    public AddMoveOperation(LiveGameService liveGames) {
        this.liveGames = liveGames;
    }

    @Override
    public Output execute(Input input) {
        String id = input.get("id"), participant = input.get("participant");
        try {
            Move move = moveOf(input);
            liveGames.check(id, participant, move);
            liveGames.play(id, participant, move);
            return Response.ok(Map.of("move", move.toUci()));
        } catch (InvalidMoveException | IllegalArgumentException e) {
            return Response.error(400, e.getMessage());
        }
    }

    private static Move moveOf(Input input) {
        String from = input.get("from"), to = input.get("to"), promotion = input.get("promotion");
        if (from == null || to == null) throw new IllegalArgumentException("Missing from or to");
        return new Move(Square.from(from), Square.from(to),
                promotion == null ? null : PieceType.fromSymbol(promotion.charAt(0)));
    }
}
