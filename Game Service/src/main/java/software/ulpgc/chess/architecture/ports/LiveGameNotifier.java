package software.ulpgc.chess.architecture.ports;

import software.ulpgc.chess.architecture.model.Color;
import software.ulpgc.chess.architecture.model.live.LiveGame;

import java.util.Optional;

/** Puerto de salida para avisar a los participantes conectados (WebSocket, SSE...). */
public interface LiveGameNotifier {
    /** Confirma al participante que ha entrado y con qué papel (color, o vacío si es espectador). */
    void joined(String participantId, Optional<Color> color, LiveGame game);

    /** Envía el estado actual a todos los participantes de la partida. */
    void stateChanged(LiveGame game);
}
