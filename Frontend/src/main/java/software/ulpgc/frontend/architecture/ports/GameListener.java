package software.ulpgc.frontend.architecture.ports;

import software.ulpgc.frontend.architecture.model.Side;
import software.ulpgc.frontend.architecture.model.GameState;

import java.util.List;

/** Lo que el servidor avisa durante una partida. */
public interface GameListener {
    /** @param side el color del usuario, o null si es espectador */
    void onJoined(Side side);

    void onState(GameState state);

    void onLegalMoves(String from, List<String> targets);

    void onError(String message);

    void onDisconnected();
}
