package software.ulpgc.chess.architecture.ports;

import software.ulpgc.chess.architecture.domain.model.State;

public interface StateDeserializer {
    State deserialize(String statePart);
}
