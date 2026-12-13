package tests;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.architecture.application.LiveGameService;
import software.ulpgc.chess.architecture.domain.exception.GameNotFoundException;
import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.exception.UnauthorizedException;
import software.ulpgc.chess.architecture.domain.model.Color;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.live.StoredGame;
import software.ulpgc.chess.architecture.domain.live.EndReason;
import software.ulpgc.chess.architecture.domain.live.LiveGame;
import software.ulpgc.chess.architecture.domain.live.Players;
import software.ulpgc.chess.architecture.ports.GameRepository;
import software.ulpgc.chess.architecture.ports.LiveGameNotifier;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** El caso de uso de la partida en vivo con los puertos sustituidos por dobles en memoria. */
class LiveGameServiceTest {
    private static final String GAME = "11111111-2222-3333-4444-555555555555";

    private final Map<String, StoredGame> storage = new HashMap<>();
    private final GameRepository games = new GameRepository() {
        public Optional<StoredGame> load(String id) { return Optional.ofNullable(storage.get(id)); }
        public void save(StoredGame game) { storage.put(game.id(), game); }
    };
    private final List<String> notifications = new ArrayList<>();
    private LiveGame lastState;
    private final LiveGameNotifier notifier = new LiveGameNotifier() {
        public void joined(String participant, Optional<Color> color) {
            notifications.add("joined " + participant + " " + color.map(Color::name).orElse("SPECTATOR"));
        }
        public void stateChanged(LiveGame game) { lastState = game; }
    };
    private LiveGameService service;

    @BeforeEach void setUp() {
        storage.put(GAME, StoredGame.empty(GAME));
        Map<String, String> users = Map.of("t-ana", "ana", "t-bob", "bob", "t-eva", "eva");
        service = new LiveGameService(games,
                gameId -> gameId.equals(GAME) ? Optional.of(new Players("ana", "bob")) : Optional.empty(),
                token -> Optional.ofNullable(users.get(token)),
                notifier, 300);
    }

    @Test void rejectsInvalidSessions() {
        assertThatThrownBy(() -> service.join(GAME, "c1", "falso")).isInstanceOf(UnauthorizedException.class);
    }

    @Test void rejectsGamesWithoutMatch() {
        String other = "99999999-2222-3333-4444-555555555555";
        storage.put(other, StoredGame.empty(other));
        assertThatThrownBy(() -> service.join(other, "c1", "t-ana")).isInstanceOf(GameNotFoundException.class);
        assertThatThrownBy(() -> service.join("no-existe", "c1", "t-ana")).isInstanceOf(GameNotFoundException.class);
    }

    @Test void playersAndSpectatorsJoinAndEveryMoveIsSaved() {
        service.join(GAME, "c-ana", "t-ana");
        service.join(GAME, "c-bob", "t-bob");
        service.join(GAME, "c-eva", "t-eva");
        assertThat(notifications).containsExactly("joined c-ana WHITE", "joined c-bob BLACK", "joined c-eva SPECTATOR");

        service.play(GAME, "c-ana", Move.fromUci("e2e4"));
        assertThat(storage.get(GAME).moves()).containsExactly("e2e4");

        assertThatThrownBy(() -> service.play(GAME, "c-eva", Move.fromUci("e7e5")))
                .isInstanceOf(InvalidMoveException.class).hasMessageContaining("espectadores");
    }

    @Test void resignationIsSaved() {
        service.join(GAME, "c-ana", "t-ana");
        service.join(GAME, "c-bob", "t-bob");
        service.resign(GAME, "c-bob");
        assertThat(storage.get(GAME).endReason()).isEqualTo(EndReason.RESIGNED);
        assertThat(storage.get(GAME).winner()).isEqualTo(Color.WHITE);
    }

    @Test void disconnectingDuringTheGameLosesIt() {
        service.join(GAME, "c-ana", "t-ana");
        service.join(GAME, "c-bob", "t-bob");
        service.leave(GAME, "c-ana");
        assertThat(storage.get(GAME).endReason()).isEqualTo(EndReason.ABANDONED);
        assertThat(storage.get(GAME).winner()).isEqualTo(Color.BLACK);
    }

    @Test void whenEveryoneLeavesTheGameIsReloadedFromStorageOnTheNextJoin() {
        service.join(GAME, "c-ana", "t-ana");
        service.leave(GAME, "c-ana"); // aún no había empezado: no es abandono
        assertThat(storage.get(GAME).endReason()).isNull();

        storage.put(GAME, new StoredGame(GAME, List.of("e2e4", "e7e5"), null, null));
        service.join(GAME, "c-ana", "t-ana");
        assertThat(lastState.history()).containsExactly("e2e4", "e7e5");
    }
}
