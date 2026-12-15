package software.ulpgc.chess.infrastructure.websocket;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import software.ulpgc.chess.architecture.domain.model.Color;
import software.ulpgc.chess.architecture.domain.model.Square;
import software.ulpgc.chess.architecture.domain.live.LiveGame;
import software.ulpgc.chess.architecture.ports.BoardSerializer;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** JSON messages the server sends to the frontend: "joined", "state", "legal" and "error". */
public class ServerMessages {
    private final Gson gson = new GsonBuilder().serializeNulls().create();
    private final BoardSerializer boardSerializer;

    public ServerMessages(BoardSerializer boardSerializer) {
        this.boardSerializer = boardSerializer;
    }

    public String joined(Optional<Color> color) {
        return gson.toJson(Map.of("type", "joined", "role", color.map(Color::name).orElse("SPECTATOR")));
    }

    public String error(String message) {
        return gson.toJson(Map.of("type", "error", "message", message));
    }

    public String legal(Square from, List<Square> targets) {
        return gson.toJson(Map.of(
                "type", "legal",
                "from", from.notation(),
                "to", targets.stream().map(Square::notation).toList()));
    }

    public String state(LiveGame game) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("type", "state");
        state.put("gameId", game.gameId());
        state.put("whitePlayerId", game.players().whiteUserId());
        state.put("blackPlayerId", game.players().blackUserId());
        state.put("fen", boardSerializer.serialize(game.board()));
        state.put("turn", game.turn().name());
        state.put("started", game.isStarted());
        state.put("over", game.isOver());
        state.put("status", game.status());
        state.put("winner", game.winner().map(Color::name).orElse(null));
        state.put("inCheck", game.isInCheck());
        state.put("whiteTime", game.secondsLeft(Color.WHITE));
        state.put("blackTime", game.secondsLeft(Color.BLACK));
        state.put("history", game.history());
        state.put("capturedByWhite", game.capturedBy(Color.WHITE));
        state.put("capturedByBlack", game.capturedBy(Color.BLACK));
        state.put("lastCapture", game.lastCapture().map(capture -> Map.of(
                "square", capture.square().notation(),
                "piece", capture.piece().type().name(),
                "color", capture.piece().color().name())).orElse(null));
        game.lastMove().ifPresent(move -> state.put("lastMove", Map.of(
                "from", move.from().notation(),
                "to", move.to().notation())));
        return gson.toJson(state);
    }
}
