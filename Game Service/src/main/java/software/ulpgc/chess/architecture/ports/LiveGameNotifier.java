package software.ulpgc.chess.architecture.ports;

import software.ulpgc.chess.architecture.domain.model.Color;
import software.ulpgc.chess.architecture.domain.live.LiveGame;

import java.util.Optional;

/** Notifies the participants connected to a game. The application does not know there are WebSockets underneath. */
public interface LiveGameNotifier {
    /** Confirms to the participant that they have joined and as which color (empty for a spectator). */
    void joined(String participantId, Optional<Color> color);

    /** Sends the state of the game to all its participants. */
    void stateChanged(LiveGame game);
}
