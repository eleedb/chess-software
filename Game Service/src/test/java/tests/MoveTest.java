package tests;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.architecture.domain.model.Move;

import static org.assertj.core.api.Assertions.assertThat;

class MoveTest {
    private static Move move(String uci) {
        return Move.fromUci(uci);
    }

    @Test void measuresDistancesInBothDirections() {
        assertThat(move("b1c3").fileDifference()).isEqualTo(1);
        assertThat(move("c3b1").rankDifference()).isEqualTo(2);
        assertThat(move("e2e4").rankDirection()).isEqualTo(1);
        assertThat(move("e7e5").rankDirection()).isEqualTo(-1);
    }

    @Test void recognisesStraightMoves() {
        assertThat(move("a1h1").isHorizontal()).isTrue();
        assertThat(move("a1a8").isVertical()).isTrue();
        assertThat(move("a1h1").isStraight() && move("a1a8").isStraight()).isTrue();
        assertThat(move("a1b3").isStraight()).isFalse();
    }

    @Test void recognisesDiagonalMoves() {
        assertThat(move("a1h8").isDiagonal()).isTrue();
        assertThat(move("h8a1").isDiagonal()).isTrue();
        assertThat(move("a1b3").isDiagonal()).isFalse();
    }

    @Test void recognisesSingleStepsAndLShapes() {
        assertThat(move("e1f2").isSingleStep()).isTrue();
        assertThat(move("e1e3").isSingleStep()).isFalse();
        assertThat(move("g1f3").isLShape()).isTrue();
        assertThat(move("g1f2").isLShape()).isFalse();
    }

    @Test void stayingInPlaceHasNoShape() {
        Move still = move("d4d4");
        assertThat(still.isStraight() || still.isDiagonal() || still.isSingleStep() || still.isLShape()).isFalse();
    }
}
