package tests;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.architecture.application.GameLocks;
import software.ulpgc.chess.architecture.application.LiveGameService;
import software.ulpgc.chess.architecture.domain.exception.GameNotFoundException;
import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.exception.UnauthorizedException;
import software.ulpgc.chess.architecture.model.Color;
import software.ulpgc.chess.architecture.model.Square;
import software.ulpgc.chess.architecture.model.StoredGame;
import software.ulpgc.chess.architecture.model.live.EndReason;
import software.ulpgc.chess.architecture.model.live.LiveGame;
import software.ulpgc.chess.architecture.model.live.Players;
import software.ulpgc.chess.architecture.ports.GameStore;
import software.ulpgc.chess.architecture.ports.LiveGameNotifier;
import software.ulpgc.chess.infrastructure.adapters.InMemoryLiveGameRepository;
import software.ulpgc.chess.infrastructure.adapters.JsonGameCodec;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Caso de uso de la partida en vivo con los puertos sustituidos por dobles en memoria. */
class LiveGameServiceTest {
    private static final String GAME = "11111111-2222-3333-4444-555555555555";

    private final Map<String, String> files = new HashMap<>();
    private final GameStore store = new GameStore() {
        public String load(String id) {
            if (!files.containsKey(id)) throw new GameNotFoundException(id);
            return files.get(id);
        }
        public void save(String id, String game) { files.put(id, game); }
    };
    private final JsonGameCodec codec = new JsonGameCodec();
    private final List<String> notifications = new ArrayList<>();
    private final LiveGameNotifier notifier = new LiveGameNotifier() {
        public void joined(String participant, Optional<Color> color, LiveGame game) {
            notifications.add("joined " + participant + " " + color.map(Color::name).orElse("SPECTATOR"));
        }
        public void stateChanged(LiveGame game) { notifications.add("state " + game.status()); }
    };
    private final InMemoryLiveGameRepository liveGames = new InMemoryLiveGameRepository();
    private LiveGameService service;

    @BeforeEach void setUp() {
        files.put(GAME, codec.encode(new StoredGame(GAME, List.of())));
        Map<String, String> tokens = Map.of("t-ana", "ana", "t-bob", "bob", "t-eva", "eva");
        service = new LiveGameService(liveGames, store, codec,
                gameId -> gameId.equals(GAME) ? Optional.of(new Players("ana", "bob")) : Optional.empty(),
                token -> Optional.ofNullable(tokens.get(token)),
                notifier, new GameLocks(), 300);
    }

    private StoredGame saved() { return codec.decode(files.get(GAME)); }

    @Test void rejectsInvalidSessions() {
        assertThatThrownBy(() -> service.join(GAME, "c1", "falso")).isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> service.join(GAME, "c1", null)).isInstanceOf(UnauthorizedException.class);
    }

    @Test void rejectsGamesWithoutMatch() {
        String other = "99999999-2222-3333-4444-555555555555";
        files.put(other, codec.encode(new StoredGame(other, List.of())));
        assertThatThrownBy(() -> service.join(other, "c1", "t-ana")).isInstanceOf(GameNotFoundException.class);
        assertThatThrownBy(() -> service.join("no-es-un-uuid", "c1", "t-ana")).isInstanceOf(GameNotFoundException.class);
    }

    @Test void playersAndSpectatorsJoinAndEveryMoveIsPersisted() {
        service.join(GAME, "c-ana", "t-ana");
        service.join(GAME, "c-bob", "t-bob");
        service.join(GAME, "c-eva", "t-eva");
        assertThat(notifications).contains("joined c-ana WHITE", "joined c-bob BLACK", "joined c-eva SPECTATOR");

        service.play(GAME, "c-ana", Square.from("e2"), Square.from("e4"), null);
        assertThat(saved().moves()).containsExactly("e2e4");

        assertThatThrownBy(() -> service.play(GAME, "c-eva", Square.from("e7"), Square.from("e5"), null))
                .isInstanceOf(InvalidMoveException.class).hasMessageContaining("espectadores");
    }

    @Test void resignationAndAbandonmentArePersisted() {
        service.join(GAME, "c-ana", "t-ana");
        service.join(GAME, "c-bob", "t-bob");
        service.resign(GAME, "c-bob");
        assertThat(saved().endReason()).isEqualTo(EndReason.RESIGNED);
        assertThat(saved().winner()).isEqualTo(Color.WHITE);
    }

    @Test void disconnectingDuringTheGameLosesIt() {
        service.join(GAME, "c-ana", "t-ana");
        service.join(GAME, "c-bob", "t-bob");
        service.leave(GAME, "c-ana");
        assertThat(saved().endReason()).isEqualTo(EndReason.ABANDONED);
        assertThat(saved().winner()).isEqualTo(Color.BLACK);
    }

    @Test void liveGameIsReleasedWhenEveryoneLeavesAndResumedLater() {
        service.join(GAME, "c-ana", "t-ana");
        service.leave(GAME, "c-ana"); // aún no había empezado: no es abandono
        assertThat(liveGames.find(GAME)).isEmpty();
        assertThat(saved().endedOffBoard()).isFalse();

        files.put(GAME, codec.encode(new StoredGame(GAME, List.of("e2e4", "e7e5"))));
        service.join(GAME, "c-ana", "t-ana");
        assertThat(liveGames.find(GAME)).hasValueSatisfying(g -> assertThat(g.history()).containsExactly("e2e4", "e7e5"));
    }
}
