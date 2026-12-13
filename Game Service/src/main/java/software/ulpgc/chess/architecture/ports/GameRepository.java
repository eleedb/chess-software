package software.ulpgc.chess.architecture.ports;

import software.ulpgc.chess.architecture.domain.live.StoredGame;

import java.util.Optional;

public interface GameRepository {
    Optional<StoredGame> load(String id);

    void save(StoredGame game);
}
