package tests;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.architecture.domain.MoveAction;
import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.model.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GameMoveTest {

    private static Game move(Game game, String uci) {
        return new MoveAction(game).execute(Move.fromUci(uci));
    }

    @Test void validPawnMoveUpdatesBoardAndTurn() {
        Game game = move(new Game(), "e2e4");

        assertThat(game.board().pieceAt(Square.from("e2"))).isNull();
        assertThat(game.board().pieceAt(Square.from("e4"))).isEqualTo(Piece.WhitePawn);
        assertThat(game.turn()).isEqualTo(Color.BLACK);
    }

    @Test void queenCannotJumpOverPieces() {
        Game game = new Game();

        assertThatThrownBy(() -> move(game, "d1h5")).isInstanceOf(InvalidMoveException.class);
        assertThat(game.turn()).isEqualTo(Color.WHITE);
    }

    @Test void cannotMoveTheOpponentsPieces() {
        assertThatThrownBy(() -> move(new Game(), "e7e5")).isInstanceOf(InvalidMoveException.class);
    }

    @Test void iteratesOverItsMovesInOrder() {
        Game game = move(move(new Game(), "e2e4"), "e7e5");
        assertThatThrownBy(() -> move(game, "e4e5")).isInstanceOf(InvalidMoveException.class);

        assertThat(game).containsExactly(Move.fromUci("e2e4"), Move.fromUci("e7e5"));
    }

    @Test void movingDoesNotChangeTheOriginalGame() {
        Game original = new Game();
        Game moved = move(original, "e2e4");

        assertThat(moved).hasSize(1);
        assertThat(original).isEmpty();
        assertThat(original.position()).isEqualTo(Position.initial());
        var iterator = moved.iterator();
        iterator.next();
        assertThatThrownBy(iterator::remove).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test void cannotMoveWhenTheGameIsOver() {
        Game mate = move(move(move(move(new Game(), "f2f3"), "e7e5"), "g2g4"), "d8h4");

        assertThatThrownBy(() -> move(mate, "a2a3")).isInstanceOf(InvalidMoveException.class).hasMessage("La partida ha terminado.");
    }
}
