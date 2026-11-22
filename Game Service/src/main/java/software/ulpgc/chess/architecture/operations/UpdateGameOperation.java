package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.Response;
import software.ulpgc.chess.architecture.application.GameLocks;
import software.ulpgc.chess.architecture.domain.exception.GameNotFoundException;
import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.StoredGame;
import software.ulpgc.chess.architecture.ports.GameCodec;
import software.ulpgc.chess.architecture.ports.GameStore;
import software.ulpgc.chess.architecture.ports.LiveGameRepository;

import java.util.UUID;

/** POST /api/games/{id}/moves: añade una jugada a una partida guardada (uso por API, sin reloj ni sesión). */
public class UpdateGameOperation implements Operation {
    private final GameStore store;
    private final GameCodec codec;
    private final GameLocks locks;
    private final LiveGameRepository liveGames;

    public UpdateGameOperation(GameStore store, GameCodec codec, GameLocks locks, LiveGameRepository liveGames) {
        this.store = store;
        this.codec = codec;
        this.locks = locks;
        this.liveGames = liveGames;
    }

    @Override
    public Output execute(Input input) {
        String id;
        try {
            id = UUID.fromString(input.get("id")).toString();
        } catch (RuntimeException e) {
            return Response.error(400, "Invalid id");
        }
        String from = input.get("from"), to = input.get("to"), promotion = input.get("promotion");
        if (from == null || to == null) return Response.error(400, "Missing from/to");
        String uci = (from + to + (promotion == null ? "" : promotion)).toLowerCase();

        synchronized (locks.of(id)) {
            // Si se está jugando en vivo, el estado bueno está en memoria (reloj, asientos): no lo pisamos
            if (liveGames.find(id).isPresent())
                return Response.error(409, "La partida se está jugando en vivo; mueve desde el tablero");
            try {
                StoredGame stored = codec.decode(store.load(id));
                if (stored.endedOffBoard()) return Response.error(400, "La partida ha terminado: " + stored.endReason());
                Game game = stored.replay();
                game.makeMove(Move.fromUci(uci, game.getCurrentTurn()));
                String json = codec.encode(stored.withMove(uci));
                store.save(id, json);
                return Response.json(200, json);
            } catch (GameNotFoundException e) {
                return Response.error(404, "Game not found");
            } catch (InvalidMoveException | IllegalArgumentException e) {
                return Response.error(400, e.getMessage());
            }
        }
    }
}
