package tests;

import org.junit.jupiter.api.Test;
import software.ulpgc.frontend.architecture.application.Lobby;
import software.ulpgc.frontend.architecture.application.PlayerNames;
import software.ulpgc.frontend.architecture.exception.BackendException;
import software.ulpgc.frontend.architecture.exception.NotFoundException;
import software.ulpgc.frontend.architecture.model.PlayedGame;
import software.ulpgc.frontend.architecture.model.Side;
import software.ulpgc.frontend.architecture.model.User;
import software.ulpgc.frontend.infrastructure.mock.MockBackend;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The lobby use cases with MockBackend. */
class LobbyTest {
    private final MockBackend backend = new MockBackend(0);
    private final User ana = backend.login("ana", "secret1234");
    private final Lobby lobby = new Lobby(backend, new PlayerNames(backend));

    @Test void theGameStartsWhenTheRivalEnters() {
        String code = lobby.openRoom();
        assertThat(lobby.startedGame(code)).isPresent();
    }

    @Test void joiningIgnoresCaseAndSpaces() {
        String gameId = lobby.join(" abcd ");
        assertThat(lobby.watch("ABCD")).isEqualTo(gameId);
    }

    @Test void theCodeMustHaveFourCharacters() {
        assertThatThrownBy(() -> lobby.join("abc")).isInstanceOf(BackendException.class)
                .hasMessage("Enter a 4-character code.");
    }

    @Test void watchingAnUnknownRoomFails() {
        assertThatThrownBy(() -> lobby.watch("ZZZZ")).isInstanceOf(NotFoundException.class);
    }

    @Test void theHistoryShowsRivalAndSide() {
        lobby.join("abcd");
        assertThat(lobby.gamesOf(ana.userId())).singleElement()
                .extracting(PlayedGame::rival, PlayedGame::side).containsExactly("Mock rival", Side.BLACK);
    }

    @Test void thePgnCarriesNamesAndDate() {
        String gameId = lobby.join("abcd");
        String today = LocalDate.now().toString().replace('-', '.');
        assertThat(lobby.pgnOf(ana.userId(), gameId))
                .contains("[White \"Mock rival\"]", "[Black \"ana\"]", "[Date \"" + today + "\"]");
    }

    @Test void onlyThePgnOfYourOwnGamesIsShown() {
        assertThatThrownBy(() -> lobby.pgnOf(ana.userId(), "other")).isInstanceOf(NotFoundException.class);
    }
}
