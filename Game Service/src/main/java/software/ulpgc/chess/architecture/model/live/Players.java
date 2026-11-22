package software.ulpgc.chess.architecture.model.live;

import software.ulpgc.chess.architecture.model.Color;

import java.util.Optional;

/** Qué usuario juega con cada color (dato que pertenece a MatchService). */
public record Players(String whiteUserId, String blackUserId) {

    public Optional<Color> colorOf(String userId) {
        if (whiteUserId.equals(userId)) return Optional.of(Color.WHITE);
        if (blackUserId.equals(userId)) return Optional.of(Color.BLACK);
        return Optional.empty();
    }

    public String of(Color color) {
        return color == Color.WHITE ? whiteUserId : blackUserId;
    }
}
