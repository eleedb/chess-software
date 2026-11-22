package tests;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.model.*;
import software.ulpgc.chess.infrastructure.adapters.FEN.FenBoardDeserializer;
import software.ulpgc.chess.infrastructure.adapters.FEN.FenPositionDeserializer;
import software.ulpgc.chess.infrastructure.adapters.FEN.FenStateDeserializer;

import static org.assertj.core.api.Assertions.*;

class GameRulesTest {
    private final FenPositionDeserializer fen =
            new FenPositionDeserializer(new FenBoardDeserializer(), new FenStateDeserializer());

    private void play(Game g, String uci) { g.makeMove(Move.fromUci(uci, g.getCurrentTurn())); }

    @Test void foolsMateIsCheckmate() {
        Game g = new Game(Board.initial(), State.initial());
        for (String m : new String[]{"f2f3", "e7e5", "g2g4", "d8h4"}) play(g, m);
        assertThat(g.getStatus()).isEqualTo(GameStatus.CHECKMATE);
    }

    @Test void pawnGivesCheckDiagonally() {
        Game g = fen.deserialize("4k3/8/8/8/8/8/3p4/4K3 w - - 0 1");
        assertThat(g.isInCheck()).isTrue();
    }

    @Test void kingsideCastlingMovesRook() {
        Game g = fen.deserialize("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1");
        play(g, "e1g1");
        assertThat(g.getBoard().pieceAt("g1")).isEqualTo(Piece.WhiteKing);
        assertThat(g.getBoard().pieceAt("f1")).isEqualTo(Piece.WhiteRook);
    }

    @Test void cannotCastleThroughAttackedSquare() {
        Game g = fen.deserialize("r3k2r/8/8/8/8/8/5r2/R3K2R w KQkq - 0 1");
        assertThatThrownBy(() -> play(g, "e1g1")).isInstanceOf(InvalidMoveException.class);
    }

    @Test void enPassantRemovesCapturedPawn() {
        Game g = fen.deserialize("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1");
        play(g, "e5d6");
        assertThat(g.getBoard().pieceAt("d5")).isNull();
    }

    @Test void kingAndBishopVsKingIsDraw() {
        Game g = fen.deserialize("4k3/8/8/8/8/8/8/4KB2 w - - 0 1");
        assertThat(g.getStatus()).isEqualTo(GameStatus.INSUFFICIENT_MATERIAL);
    }

    @Test void invalidSquareThrows() {
        assertThatThrownBy(() -> Square.from("z9")).isInstanceOf(IllegalArgumentException.class);
    }
}