package software.ulpgc.chess.infrastructure.network.protocol;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import software.ulpgc.chess.architecture.model.Color;
import software.ulpgc.chess.architecture.model.PieceType;
import software.ulpgc.chess.architecture.model.Square;
import software.ulpgc.chess.architecture.model.live.LiveGame;
import software.ulpgc.chess.architecture.ports.BoardSerializer;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Construye los mensajes JSON que el servidor envía al navegador (tipos: joined, state, legal, error). */
public class ServerMessages {
    private final Gson gson = new GsonBuilder().serializeNulls().create();
    private final BoardSerializer boardSerializer;

    public ServerMessages(BoardSerializer boardSerializer) {
        this.boardSerializer = boardSerializer;
    }

    /** role: WHITE, BLACK o SPECTATOR. */
    public String joined(Optional<Color> color) {
        return gson.toJson(Map.of("type", "joined", "role", color.map(Color::name).orElse("SPECTATOR")));
    }

    public String error(String message) {
        return gson.toJson(Map.of("type", "error", "message", message == null ? "" : message));
    }

    public String legal(Square from, List<Square> targets) {
        Map<String, Object> reply = new LinkedHashMap<>();
        reply.put("type", "legal");
        reply.put("from", from.notation());
        reply.put("to", targets.stream().map(Square::notation).toList());
        return gson.toJson(reply);
    }

    public String state(LiveGame game) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", "state");
        m.put("gameId", game.gameId());
        m.put("whitePlayerId", game.players().whiteUserId());
        m.put("blackPlayerId", game.players().blackUserId());
        m.put("fen", boardSerializer.serialize(game.board()));
        m.put("turn", game.turn().name());
        m.put("started", game.isStarted());
        m.put("over", game.isOver());
        m.put("status", game.status());
        m.put("winner", game.winner().map(Color::name).orElse(null));
        m.put("inCheck", game.isInCheck());
        m.put("whiteTime", game.secondsLeft(Color.WHITE));
        m.put("blackTime", game.secondsLeft(Color.BLACK));
        m.put("history", game.history());
        m.put("capturedByWhite", names(game.capturedBy(Color.WHITE)));
        m.put("capturedByBlack", names(game.capturedBy(Color.BLACK)));
        m.put("lastCapture", game.lastCapture().map(c -> {
            Map<String, String> capture = new LinkedHashMap<>();
            capture.put("square", c.square().notation());
            capture.put("piece", c.piece().name());
            capture.put("color", c.color().name());
            return capture;
        }).orElse(null));
        game.lastMove().ifPresent(move -> m.put("lastMove", Map.of(
                "from", move.squareFrom().notation(),
                "to", move.squareTo().notation())));
        return gson.toJson(m);
    }

    private static List<String> names(List<PieceType> pieces) {
        return pieces.stream().map(PieceType::name).toList();
    }
}
