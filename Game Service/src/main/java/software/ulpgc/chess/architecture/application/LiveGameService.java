package software.ulpgc.chess.architecture.application;

import software.ulpgc.chess.architecture.domain.exception.GameInPlayException;
import software.ulpgc.chess.architecture.domain.exception.GameNotFoundException;
import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.exception.UnauthorizedException;
import software.ulpgc.chess.architecture.domain.model.Color;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.MoveAction;
import software.ulpgc.chess.architecture.domain.model.Square;
import software.ulpgc.chess.architecture.domain.live.StoredGame;
import software.ulpgc.chess.architecture.domain.live.LiveGame;
import software.ulpgc.chess.architecture.domain.live.Players;
import software.ulpgc.chess.architecture.ports.GameRepository;
import software.ulpgc.chess.architecture.ports.LiveGameNotifier;
import software.ulpgc.chess.architecture.ports.MatchDirectory;
import software.ulpgc.chess.architecture.ports.SessionVerifier;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Use cases of live games: joining, moving, viewing legal moves, resigning, leaving and advancing the clock.
 * Games in progress are kept in memory; after each change they are saved and the participants are notified.
 * The methods are synchronized: actions are processed one at a time and do not interfere with each other.
 */
public class LiveGameService {
    private final Map<String, LiveGame> liveGames = new HashMap<>();
    private final GameRepository games;
    private final MatchDirectory matches;
    private final SessionVerifier sessions;
    private final LiveGameNotifier notifier;
    private final int secondsPerPlayer;

    public LiveGameService(GameRepository games, MatchDirectory matches, SessionVerifier sessions,
                           LiveGameNotifier notifier, int secondsPerPlayer) {
        this.games = games;
        this.matches = matches;
        this.sessions = sessions;
        this.notifier = notifier;
        this.secondsPerPlayer = secondsPerPlayer;
    }

    /** The session's user joins the game: plays if they are one of its two players and otherwise watches. */
    public void join(String gameId, String participantId, String sessionToken) {
        String userId = sessions.userIdOf(sessionToken).orElseThrow(UnauthorizedException::new);
        synchronized (this) {
            LiveGame live = liveGames.computeIfAbsent(gameId, this::load);
            Optional<Color> color = live.join(participantId, userId);
            notifier.joined(participantId, color);
            notifier.stateChanged(live);
        }
    }

    public synchronized void play(String gameId, String participantId, Move move) {
        LiveGame live = liveGames.get(gameId);
        Color color = live.colorOf(participantId)
                .orElseThrow(() -> new InvalidMoveException("Spectators cannot move."));
        live.play(color, move);
        saveAndNotify(live);
    }

    public synchronized List<Square> legalTargets(String gameId, String participantId, Square from) {
        LiveGame live = liveGames.get(gameId);
        return live.colorOf(participantId).map(color -> live.legalTargets(color, from)).orElse(List.of());
    }

    public synchronized void resign(String gameId, String participantId) {
        LiveGame live = liveGames.get(gameId);
        Optional<Color> color = live.colorOf(participantId);
        if (color.isPresent() && live.resign(color.get())) saveAndNotify(live);
    }

    /** The participant disconnects. A player who leaves a game in progress loses it by abandonment. */
    public synchronized void leave(String gameId, String participantId) {
        LiveGame live = liveGames.get(gameId);
        if (live.leave(participantId)) saveAndNotify(live);
        if (live.isEmpty()) liveGames.remove(gameId);
    }

    /** Called every second to run the clock of all the games. */
    public synchronized void tick() {
        for (LiveGame live : liveGames.values())
            if (live.tick()) saveAndNotify(live);
    }

    /**
     * Adds a move to a stored game, with no clock or session. It is rejected if the game is being played live:
     * the valid state is in memory and the next move would overwrite this one.
     */
    public synchronized StoredGame playStored(String gameId, Move move) {
        if (liveGames.containsKey(gameId)) throw new GameInPlayException();
        StoredGame stored = games.load(gameId).orElseThrow(GameNotFoundException::new);
        if (stored.endedOffBoard()) throw new InvalidMoveException("The game is over.");
        new MoveAction(stored.replay()).execute(move);
        StoredGame updated = stored.withMove(move);
        games.save(updated);
        return updated;
    }

    private LiveGame load(String gameId) {
        StoredGame stored = games.load(gameId).orElseThrow(GameNotFoundException::new);
        Players players = matches.playersOf(gameId).orElseThrow(GameNotFoundException::new);
        return LiveGame.resume(stored, players, secondsPerPlayer);
    }

    private void saveAndNotify(LiveGame live) {
        games.save(live.snapshot());
        notifier.stateChanged(live);
    }
}
