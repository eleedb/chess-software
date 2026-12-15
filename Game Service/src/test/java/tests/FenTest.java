package tests;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import software.ulpgc.chess.architecture.domain.model.*;
import software.ulpgc.chess.infrastructure.adapters.FEN.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FenTest {
    private static final String INITIAL = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
    private final FenPositionDeserializer deserializer =
            new FenPositionDeserializer(new FenBoardDeserializer(), new FenStateDeserializer());

    @Test void readsTheInitialPosition() {
        assertThat(deserializer.deserialize(INITIAL)).isEqualTo(Position.initial());
    }

    @ParameterizedTest
    @ValueSource(strings = {INITIAL,
            "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1",
            "r3k2r/8/8/8/8/8/5r2/R3K2R w Kq - 12 34"})
    void writesBackWhatItReads(String fen) {
        Position position = deserializer.deserialize(fen);
        assertThat(new FenBoardSerializer().serialize(position.board())).isEqualTo(fen.split(" ")[0]);
        assertThat(new FenStateSerializer().serialize(position.state())).isEqualTo(fen.split(" ", 3)[2]);
        assertThat(position.turn()).isEqualTo(fen.split(" ")[1].equals("w") ? Color.WHITE : Color.BLACK);
        assertThat(new FenPositionSerializer(new FenBoardSerializer(), new FenStateSerializer()).serialize(position)).isEqualTo(fen);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "4k3/8/8/8/8/8/8/4K3 w - -", "4k3/8/8/8/8/8/4K3 w - - 0 1", "4k3/8/8/8/8/8/8/4K4 w - - 0 1",
            "4k3/8/8/8/8/8/8/4K2 w - - 0 1", "4x3/8/8/8/8/8/8/4K3 w - - 0 1", "8/8/8/8/8/8/8/4K3 w - - 0 1",
            "4k3/8/8/8/8/8/8/4K3 x - - 0 1", "4k3/8/8/8/8/8/8/4K3 w - z9 0 1"})
    void rejectsInvalidFen(String fen) {
        assertThatThrownBy(() -> deserializer.deserialize(fen)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test void testHelperReadsTheSamePositionAsTheDeserializer() {
        String fen = "r3k2r/8/8/3pP3/8/8/8/R3K2R w Kq d6";
        assertThat(Fen.parse(fen).position()).isEqualTo(deserializer.deserialize(fen + " 0 1"));
    }
}
