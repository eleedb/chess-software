package software.ulpgc.chess.architecture.ports;

import software.ulpgc.chess.architecture.domain.model.Board;

public interface BoardSerializer {
    String serialize(Board board);
}
