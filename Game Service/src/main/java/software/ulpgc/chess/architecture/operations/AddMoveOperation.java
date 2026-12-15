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
 * POST /api/games/{id}/moves: añade una jugada a una partida guardada (uso por API, sin reloj ni sesión).
 * Se valida siempre antes de guardar, aunque antes se haya llamado a {@link CheckMoveOperation}: la partida puede haber cambiado.
 */
public class AddMoveOperation implements Operation {
    private final LiveGameService liveGames;

    public AddMoveOperation(LiveGameService liveGames) {
        this.liveGames = liveGames;
    }

    @Override
    public Output execute(Input input) {
        String from = input.get("from"), to = input.get("to"), promotion = input.get("promotion");
        if (from == null || to == null) return Response.error(400, "Faltan from o to");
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
