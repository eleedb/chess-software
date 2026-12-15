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
 * Casos de uso de las partidas en vivo: entrar, mover, ver jugadas legales, rendirse, salir y avanzar el reloj.
 * Las partidas en juego se tienen en memoria; tras cada cambio se guardan y se avisa a los participantes.
 * Los métodos están sincronizados: las acciones se procesan de una en una y no se pisan entre sí.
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

    /** El usuario de la sesión entra en la partida: juega si es uno de sus dos jugadores y si no, la mira. */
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
                .orElseThrow(() -> new InvalidMoveException("Los espectadores no pueden mover."));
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

    /** El participante se desconecta. Si era un jugador con la partida en marcha, la pierde por abandono. */
    public synchronized void leave(String gameId, String participantId) {
        LiveGame live = liveGames.get(gameId);
        if (live.leave(participantId)) saveAndNotify(live);
        if (live.isEmpty()) liveGames.remove(gameId);
    }

    /** Se llama cada segundo para hacer correr el reloj de todas las partidas. */
    public synchronized void tick() {
        for (LiveGame live : liveGames.values())
            if (live.tick()) saveAndNotify(live);
    }

    /**
     * Añade una jugada a una partida guardada, sin reloj ni sesión. Si se está jugando en vivo se rechaza:
     * el estado bueno está en memoria y la siguiente jugada pisaría esta.
     */
    public synchronized StoredGame playStored(String gameId, Move move) {
        if (liveGames.containsKey(gameId)) throw new GameInPlayException();
        StoredGame stored = games.load(gameId).orElseThrow(GameNotFoundException::new);
        if (stored.endedOffBoard()) throw new InvalidMoveException("La partida ha terminado.");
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
