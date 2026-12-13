package tests;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.game.Game;
import software.ulpgc.chess.architecture.domain.game.GameStatus;
import software.ulpgc.chess.architecture.domain.model.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GameRulesTest {

    private static void play(Game game, String... moves) {
        for (String uci : moves) game.makeMove(Move.fromUci(uci));
    }

    @Test void foolsMateIsCheckmate() {
        Game game = new Game();
        play(game, "f2f3", "e7e5", "g2g4", "d8h4");
        assertThat(game.status()).isEqualTo(GameStatus.CHECKMATE);
    }

    @Test void pawnGivesCheckDiagonally() {
        assertThat(Fen.parse("4k3/8/8/8/8/8/3p4/4K3 w - -").isInCheck()).isTrue();
    }

    @Test void kingsideCastlingMovesRook() {
        Game game = Fen.parse("r3k2r/8/8/8/8/8/8/R3K2R w KQkq -");
        play(game, "e1g1");
        assertThat(game.board().pieceAt(Square.from("g1"))).isEqualTo(new Piece(Color.WHITE, PieceType.KING));
        assertThat(game.board().pieceAt(Square.from("f1"))).isEqualTo(new Piece(Color.WHITE, PieceType.ROOK));
    }

    @Test void cannotCastleThroughAttackedSquare() {
        Game game = Fen.parse("r3k2r/8/8/8/8/8/5r2/R3K2R w KQkq -");
        assertThatThrownBy(() -> play(game, "e1g1")).isInstanceOf(InvalidMoveException.class);
    }

    @Test void cannotCastleAfterTheKingHasMoved() {
        Game game = Fen.parse("r3k2r/8/8/8/8/8/8/R3K2R w KQkq -");
        play(game, "e1f1", "a8b8", "f1e1", "b8a8");
        assertThatThrownBy(() -> play(game, "e1g1")).isInstanceOf(InvalidMoveException.class);
    }

    @Test void enPassantRemovesCapturedPawn() {
        Game game = Fen.parse("4k3/8/8/3pP3/8/8/8/4K3 w - d6");
        play(game, "e5d6");
        assertThat(game.board().pieceAt(Square.from("d5"))).isNull();
    }

    @Test void pawnPromotesToTheChosenPiece() {
        Game game = Fen.parse("4k3/P7/8/8/8/8/8/4K3 w - -");
        play(game, "a7a8n");
        assertThat(game.board().pieceAt(Square.from("a8"))).isEqualTo(new Piece(Color.WHITE, PieceType.KNIGHT));
    }

    @Test void kingAndBishopVsKingIsDraw() {
        assertThat(Fen.parse("4k3/8/8/8/8/8/8/4KB2 w - -").status()).isEqualTo(GameStatus.INSUFFICIENT_MATERIAL);
    }

    @Test void stalemateWhenTheKingCannotMoveButIsNotInCheck() {
        assertThat(Fen.parse("7k/5Q2/6K1/8/8/8/8/8 b - -").status()).isEqualTo(GameStatus.STALEMATE);
    }

    @Test void repeatingThePositionThreeTimesIsDraw() {
        Game game = new Game();
        play(game, "g1f3", "g8f6", "f3g1", "f6g8", "g1f3", "g8f6", "f3g1", "f6g8");
        assertThat(game.status()).isEqualTo(GameStatus.THREEFOLD_REPETITION);
    }
}
