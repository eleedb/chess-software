package tests;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.game.Game;
import software.ulpgc.chess.architecture.domain.model.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GameMoveTest {

    @Test void validPawnMoveUpdatesBoardAndTurn() {
        Game game = new Game();

        game.makeMove(Move.fromUci("e2e4"));

        assertThat(game.board().pieceAt(Square.from("e2"))).isNull();
        assertThat(game.board().pieceAt(Square.from("e4"))).isEqualTo(new Piece(Color.WHITE, PieceType.PAWN));
        assertThat(game.turn()).isEqualTo(Color.BLACK);
    }

    @Test void queenCannotJumpOverPieces() {
        Game game = new Game();

        assertThatThrownBy(() -> game.makeMove(Move.fromUci("d1h5"))).isInstanceOf(InvalidMoveException.class);
        assertThat(game.turn()).isEqualTo(Color.WHITE);
    }

    @Test void cannotMoveTheOpponentsPieces() {
        Game game = new Game();

        assertThatThrownBy(() -> game.makeMove(Move.fromUci("e7e5"))).isInstanceOf(InvalidMoveException.class);
    }
}
