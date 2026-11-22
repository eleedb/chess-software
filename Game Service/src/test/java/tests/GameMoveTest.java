package tests;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.model.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static software.ulpgc.chess.architecture.model.File.*;
import static software.ulpgc.chess.architecture.model.Rank.*;

/** Comprobaciones que antes estaban como asserts en model/Main.java (test2 y test3). */
class GameMoveTest {

    @Test void validPawnMoveUpdatesBoardAndTurn() {
        Game game = new Game(Board.initial(), State.initial());
        Square e2 = new Square(E, R2), e4 = new Square(E, R4);

        game.makeMove(new Move(e2, e4, Color.WHITE));

        assertThat(game.getBoard().pieceAt(e2)).isNull();
        assertThat(game.getBoard().pieceAt(e4).type()).isEqualTo(PieceType.PAWN);
        assertThat(game.getCurrentTurn()).isEqualTo(Color.BLACK);
    }

    @Test void queenCannotJumpOverPieces() {
        Game game = new Game(Board.initial(), State.initial());

        assertThatThrownBy(() -> game.makeMove(new Move(new Square(D, R1), new Square(H, R5), Color.WHITE)))
                .isInstanceOf(InvalidMoveException.class);
        assertThat(game.getCurrentTurn()).isEqualTo(Color.WHITE);
    }
}
