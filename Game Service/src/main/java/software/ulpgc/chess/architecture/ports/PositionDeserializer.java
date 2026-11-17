package software.ulpgc.chess.architecture.ports;

import software.ulpgc.chess.architecture.domain.model.Game;

public interface PositionDeserializer {
    Game deserialize(String fen);
}
