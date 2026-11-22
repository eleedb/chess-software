package software.ulpgc.match.architecture.ports;

import software.ulpgc.match.architecture.model.Match;

import java.util.List;
import java.util.Optional;

public interface MatchRepository {
    void save(Match match);

    Optional<Match> findById(String id);

    List<Match> findByPlayer(String playerId);

    Optional<Match> findByGame(String gameId);
}
