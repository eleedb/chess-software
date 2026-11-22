package tests;

import org.junit.jupiter.api.Test;
import software.ulpgc.match.architecture.domain.exception.InvalidMatchException;
import software.ulpgc.match.architecture.domain.exception.RoomFullException;
import software.ulpgc.match.architecture.model.Room;
import software.ulpgc.match.architecture.model.RoomStatus;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Antes era el test1 (asserts) de model/Main.java en GameService. */
class RoomTest {
    private final Room room = Room.open("X7A2", "user-blancas", Instant.EPOCH);

    @Test void opensWaiting() {
        assertThat(room.status()).isEqualTo(RoomStatus.WAITING);
        assertThat(room.guestPlayerId()).isNull();
    }

    @Test void guestJoiningStartsTheMatch() {
        Room playing = room.joinPlayer("user-negras", "match-1");
        assertThat(playing.status()).isEqualTo(RoomStatus.PLAYING);
        assertThat(playing.guestPlayerId()).isEqualTo("user-negras");
        assertThat(playing.matchId()).isEqualTo("match-1");
        assertThat(room.status()).isEqualTo(RoomStatus.WAITING); // inmutable
    }

    @Test void cannotJoinAFullRoom() {
        Room playing = room.joinPlayer("user-negras", "match-1");
        assertThatThrownBy(() -> playing.joinPlayer("otro", "match-2")).isInstanceOf(RoomFullException.class);
    }

    @Test void hostCannotJoinOwnRoom() {
        assertThatThrownBy(() -> room.joinPlayer("user-blancas", "m")).isInstanceOf(InvalidMatchException.class);
    }

    @Test void cannotJoinAFinishedRoom() {
        assertThatThrownBy(() -> room.finishGame().joinPlayer("user-negras", "m")).isInstanceOf(RoomFullException.class);
    }
}
