package software.ulpgc.chess.architecture.ports;

import software.ulpgc.chess.architecture.domain.model.State;

public interface StateSerializer {
    String serialize(State state);
}
