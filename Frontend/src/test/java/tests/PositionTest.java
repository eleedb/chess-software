package tests;

import org.junit.jupiter.api.Test;
import software.ulpgc.frontend.architecture.model.Position;
import software.ulpgc.frontend.architecture.model.Side;

import static org.assertj.core.api.Assertions.assertThat;

class PositionTest {
    private final Position position = new Position("4k3/8/8/8/4P3/8/8/4K3");

    @Test void readsThePiecesOfAFen() {
        assertThat(position.pieceAt("e4")).isEqualTo('P');
        assertThat(position.pieceAt("e8")).isEqualTo('k');
        assertThat(position.pieceAt("a1")).isNull();
    }

    @Test void knowsWhoOwnsEachPiece() {
        assertThat(position.hasPieceOf(Side.WHITE, "e1")).isTrue();
        assertThat(position.hasPieceOf(Side.WHITE, "e8")).isFalse();
        assertThat(position.hasPieceOf(Side.WHITE, "a1")).isFalse();
    }
}
