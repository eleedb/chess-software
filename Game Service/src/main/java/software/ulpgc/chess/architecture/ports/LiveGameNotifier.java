package software.ulpgc.chess.architecture.ports;

import software.ulpgc.chess.architecture.domain.model.Color;
import software.ulpgc.chess.architecture.domain.live.LiveGame;

import java.util.Optional;

/** Avisa a los participantes conectados a una partida. La aplicación no sabe que por debajo hay WebSockets. */
public interface LiveGameNotifier {
    /** Confirma al participante que ha entrado y con qué color (vacío si es espectador). */
    void joined(String participantId, Optional<Color> color);

    /** Envía el estado de la partida a todos sus participantes. */
    void stateChanged(LiveGame game);
}
