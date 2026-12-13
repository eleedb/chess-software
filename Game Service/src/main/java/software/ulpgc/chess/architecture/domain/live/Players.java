package software.ulpgc.chess.architecture.domain.live;

import software.ulpgc.chess.architecture.domain.model.Color;

import java.util.Optional;

/** Qué usuario juega con cada color. Es un dato de MatchService. */
public record Players(String whiteUserId, String blackUserId) {

    public Optional<Color> colorOf(String userId) {
        if (whiteUserId.equals(userId)) return Optional.of(Color.WHITE);
        if (blackUserId.equals(userId)) return Optional.of(Color.BLACK);
        return Optional.empty();
    }
}
