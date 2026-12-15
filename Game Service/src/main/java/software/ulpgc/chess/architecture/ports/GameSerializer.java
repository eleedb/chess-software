package software.ulpgc.chess.architecture.ports;

import software.ulpgc.chess.architecture.domain.live.StoredGame;
import software.ulpgc.chess.architecture.domain.model.Game;

import java.time.LocalDate;

public interface GameSerializer {
    String serialize(Game game);

    /** A stored game, including how it ended. The names and the date are null if unknown. */
    String serialize(StoredGame game, String white, String black, LocalDate date);
}
