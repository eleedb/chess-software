package software.ulpgc.chess.architecture.ports;

import software.ulpgc.chess.architecture.domain.live.StoredGame;
import software.ulpgc.chess.architecture.domain.model.Game;

import java.time.LocalDate;

public interface GameSerializer {
    String serialize(Game game);

    /** Una partida guardada, con cómo terminó. Los nombres y la fecha son null si no se conocen. */
    String serialize(StoredGame game, String white, String black, LocalDate date);
}
