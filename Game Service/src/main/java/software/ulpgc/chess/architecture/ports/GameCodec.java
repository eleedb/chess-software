package software.ulpgc.chess.architecture.ports;

import software.ulpgc.chess.architecture.model.StoredGame;

public interface GameCodec {
    String encode(StoredGame game);
    StoredGame decode(String json);
}
