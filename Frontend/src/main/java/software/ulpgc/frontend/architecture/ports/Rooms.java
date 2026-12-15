package software.ulpgc.frontend.architecture.ports;

import software.ulpgc.frontend.architecture.model.Match;
import software.ulpgc.frontend.architecture.model.Room;

import java.time.LocalDate;
import java.util.List;

/** Salas y partidas registradas. */
public interface Rooms {
    Room open();

    Room find(String code);

    Match join(String code);

    void finish(String code);

    Match match(String matchId);

    List<Match> matchesOf(String userId);

    /** El texto de una partida en PGN, con el resultado y estos nombres y fecha. */
    String pgnOf(String gameId, String white, String black, LocalDate date);
}
