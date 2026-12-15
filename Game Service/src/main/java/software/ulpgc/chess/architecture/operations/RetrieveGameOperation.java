package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.Response;
import software.ulpgc.chess.architecture.domain.live.StoredGame;
import software.ulpgc.chess.architecture.ports.GameRepository;
import software.ulpgc.chess.architecture.ports.GameSerializer;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * GET /api/games/{id}: la partida guardada. Con {@code format=pgn} devuelve su texto en PGN, con los nombres y la fecha
 * que lleguen en {@code white}, {@code black} y {@code date} (2026-12-15): son datos de otros servicios.
 */
public class RetrieveGameOperation implements Operation {
    private final GameRepository games;
    private final GameSerializer serializer;

    public RetrieveGameOperation(GameRepository games, GameSerializer serializer) {
        this.games = games;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        try {
            Optional<StoredGame> game = games.load(UUID.fromString(input.get("id")).toString());
            if (game.isEmpty()) return Response.error(404, "Partida no encontrada");
            return Response.ok("pgn".equals(input.get("format")) ? pgn(game.get(), input) : game.get());
        } catch (DateTimeParseException e) {
            return Response.error(400, "Fecha no válida");
        } catch (IllegalArgumentException e) {
            return Response.error(400, "Id de partida no válido");
        }
    }

    private Map<String, String> pgn(StoredGame game, Input input) {
        String date = input.get("date");
        return Map.of("pgn", serializer.serialize(game, input.get("white"), input.get("black"),
                date == null ? null : LocalDate.parse(date)));
    }
}
