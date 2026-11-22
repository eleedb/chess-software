package software.ulpgc.chess.architecture.application;

import software.ulpgc.chess.architecture.domain.exception.GameNotFoundException;
import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.exception.UnauthorizedException;
import software.ulpgc.chess.architecture.model.Color;
import software.ulpgc.chess.architecture.model.PieceType;
import software.ulpgc.chess.architecture.model.Square;
import software.ulpgc.chess.architecture.model.StoredGame;
import software.ulpgc.chess.architecture.model.live.LiveGame;
import software.ulpgc.chess.architecture.model.live.Players;
import software.ulpgc.chess.architecture.ports.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Casos de uso de una partida en tiempo real: entrar, mover, pedir jugadas legales, rendirse, salir y
 * hacer correr el reloj. Carga la partida desde {@link GameStore}, la guarda tras cada cambio y avisa
 * a los participantes a través de {@link LiveGameNotifier}. No sabe nada de WebSockets.
 *
 * Orden de candados: primero la partida en vivo (synchronized(live)) y después {@link GameLocks}; nunca al revés.
 */
public class LiveGameService {
    private final LiveGameRepository liveGames;
    private final GameStore store;
    private final GameCodec codec;
    private final MatchDirectory matches;
    private final SessionVerifier sessions;
    private final LiveGameNotifier notifier;
    private final GameLocks locks;
    private final int secondsPerPlayer;

    public LiveGameService(LiveGameRepository liveGames, GameStore store, GameCodec codec, MatchDirectory matches,
                           SessionVerifier sessions, LiveGameNotifier notifier, GameLocks locks, int secondsPerPlayer) {
        this.liveGames = liveGames;
        this.store = store;
        this.codec = codec;
        this.matches = matches;
        this.sessions = sessions;
        this.notifier = notifier;
        this.locks = locks;
        this.secondsPerPlayer = secondsPerPlayer;
    }

    /**
     * Un usuario autenticado se conecta a una partida: juega si es uno de sus dos jugadores, si no, la mira.
     *
     * @throws UnauthorizedException si el token no es válido
     * @throws GameNotFoundException si la partida no existe o no pertenece a ningún Match
     * @throws software.ulpgc.chess.architecture.domain.exception.SeatTakenException si ya está conectado en otra ventana
     */
    public void join(String gameId, String participantId, String sessionToken) {
        String userId = sessionToken == null ? null : sessions.userIdOf(sessionToken).orElse(null);
        if (userId == null) throw new UnauthorizedException();

        while (true) {
            LiveGame live = loadOrGet(gameId);
            synchronized (live) {
                // Si mientras esperábamos el candado la partida se retiró (todos se fueron), la cargamos de nuevo
                if (liveGames.find(live.gameId()).orElse(null) != live) continue;
                Optional<Color> color = live.join(participantId, userId);
                notifier.joined(participantId, color, live);
                notifier.stateChanged(live);
                return;
            }
        }
    }

    public void play(String gameId, String participantId, Square from, Square to, PieceType promotion) {
        LiveGame live = find(gameId);
        synchronized (live) {
            Color color = live.colorOf(participantId)
                    .orElseThrow(() -> new InvalidMoveException("Los espectadores no pueden mover."));
            live.play(color, from, to, promotion);
            persist(live);
            notifier.stateChanged(live);
        }
    }

    public List<Square> legalTargets(String gameId, String participantId, Square from) {
        LiveGame live = find(gameId);
        synchronized (live) {
            return live.colorOf(participantId).map(color -> live.legalTargets(color, from)).orElse(List.of());
        }
    }

    public void resign(String gameId, String participantId) {
        LiveGame live = find(gameId);
        synchronized (live) {
            Optional<Color> color = live.colorOf(participantId);
            if (color.isPresent() && live.resign(color.get())) {
                persist(live);
                notifier.stateChanged(live);
            }
        }
    }

    /** El participante se desconecta. Si era un jugador con la partida en curso, la pierde por abandono. */
    public void leave(String gameId, String participantId) {
        LiveGame live;
        try {
            live = find(gameId);
        } catch (GameNotFoundException e) {
            return; // nunca llegó a entrar
        }
        synchronized (live) {
            if (live.leave(participantId)) {
                persist(live);
                notifier.stateChanged(live);
            }
            if (live.isEmpty()) liveGames.remove(live.gameId());
        }
    }

    /** Avanza un segundo el reloj de todas las partidas en vivo. */
    public void tick() {
        for (LiveGame live : liveGames.all()) {
            synchronized (live) {
                if (live.tick()) {
                    persist(live);
                    notifier.stateChanged(live);
                }
            }
        }
    }

    private LiveGame find(String gameId) {
        String id = normalize(gameId);
        return liveGames.find(id).orElseThrow(() -> new GameNotFoundException(id));
    }

    private LiveGame loadOrGet(String gameId) {
        String id = normalize(gameId);
        Optional<LiveGame> live = liveGames.find(id);
        if (live.isPresent()) return live.get();

        synchronized (locks.of(id)) {
            live = liveGames.find(id);
            if (live.isPresent()) return live.get();

            StoredGame stored = codec.decode(store.load(id));
            Players players = matches.playersOf(id).orElseThrow(() -> new GameNotFoundException(id));
            LiveGame created = LiveGame.resume(stored, players, secondsPerPlayer);
            liveGames.addIfAbsent(created);
            return created;
        }
    }

    private void persist(LiveGame live) {
        synchronized (locks.of(live.gameId())) {
            store.save(live.gameId(), codec.encode(live.snapshot()));
        }
    }

    private static String normalize(String gameId) {
        try {
            return UUID.fromString(gameId).toString();
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new GameNotFoundException(String.valueOf(gameId));
        }
    }
}
