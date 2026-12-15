package software.ulpgc.frontend.architecture.ports;

import software.ulpgc.frontend.architecture.model.Side;
import software.ulpgc.frontend.architecture.model.GameState;

import java.util.List;

/** What the server notifies during a game. */
public interface GameListener {
    /** @param side the user's color, or null for a spectator */
    void onJoined(Side side);

    void onState(GameState state);

    void onLegalMoves(String from, List<String> targets);

    void onError(String message);

    void onDisconnected();
}
