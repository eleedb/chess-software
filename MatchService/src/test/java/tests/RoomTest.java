package tests;

import org.junit.jupiter.api.Test;
import software.ulpgc.match.architecture.model.Room;
import software.ulpgc.match.architecture.model.RoomStatus;

import static org.assertj.core.api.Assertions.assertThat;

class RoomTest {
    private final Room room = Room.open("user-blancas");

    @Test void opensWaitingWithAFourCharacterCode() {
        assertThat(room.isWaiting()).isTrue();
        assertThat(room.code()).hasSize(4);
        assertThat(room.guestPlayerId()).isNull();
    }

    @Test void guestJoiningStartsTheMatch() {
        Room playing = room.join("user-negras", "match-1");
        assertThat(playing.status()).isEqualTo(RoomStatus.PLAYING);
        assertThat(playing.guestPlayerId()).isEqualTo("user-negras");
        assertThat(playing.matchId()).isEqualTo("match-1");
        assertThat(room.isWaiting()).isTrue(); // inmutable
    }

    @Test void knowsItsPlayers() {
        Room playing = room.join("user-negras", "match-1");
        assertThat(playing.hasPlayer("user-blancas")).isTrue();
        assertThat(playing.hasPlayer("user-negras")).isTrue();
        assertThat(playing.hasPlayer("otro")).isFalse();
        assertThat(room.hasPlayer("otro")).isFalse();
    }

    @Test void finishedRoomIsNoLongerWaiting() {
        assertThat(room.finish().status()).isEqualTo(RoomStatus.FINISHED);
        assertThat(room.finish().isWaiting()).isFalse();
    }
}
