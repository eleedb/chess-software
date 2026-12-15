package software.ulpgc.frontend.architecture.ports;

import software.ulpgc.frontend.architecture.model.Match;
import software.ulpgc.frontend.architecture.model.Room;

import java.time.LocalDate;
import java.util.List;

/** Rooms and recorded games. */
public interface Rooms {
    Room open();

    Room find(String code);

    Match join(String code);

    void finish(String code);

    Match match(String matchId);

    List<Match> matchesOf(String userId);

    /** The text of a game in PGN, with the result and the given names and date. */
    String pgnOf(String gameId, String white, String black, LocalDate date);
}
