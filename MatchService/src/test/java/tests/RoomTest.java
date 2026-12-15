package tests;

import org.junit.jupiter.api.Test;
import software.ulpgc.match.architecture.model.Room;
import software.ulpgc.match.architecture.model.RoomStatus;

import static org.assertj.core.api.Assertions.assertThat;

class RoomTest {
    private final Room room = Room.open("user-white");

    @Test void opensWaitingWithAFourCharacterCode() {
        assertThat(room.isWaiting()).isTrue();
        assertThat(room.code()).hasSize(4);
        assertThat(room.guestPlayerId()).isNull();
    }

    @Test void guestJoiningStartsTheMatch() {
        Room playing = room.join("user-black", "match-1");
        assertThat(playing.status()).isEqualTo(RoomStatus.PLAYING);
        assertThat(playing.guestPlayerId()).isEqualTo("user-black");
        assertThat(playing.matchId()).isEqualTo("match-1");
        assertThat(room.isWaiting()).isTrue(); // immutable
    }

    @Test void knowsItsPlayers() {
        Room playing = room.join("user-black", "match-1");
        assertThat(playing.hasPlayer("user-white")).isTrue();
        assertThat(playing.hasPlayer("user-black")).isTrue();
        assertThat(playing.hasPlayer("other")).isFalse();
        assertThat(room.hasPlayer("other")).isFalse();
    }

    @Test void finishedRoomIsNoLongerWaiting() {
        assertThat(room.finish().status()).isEqualTo(RoomStatus.FINISHED);
        assertThat(room.finish().isWaiting()).isFalse();
    }
}
