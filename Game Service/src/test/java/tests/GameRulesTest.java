package tests;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.MoveAction;
import software.ulpgc.chess.architecture.domain.model.*;
import software.ulpgc.chess.architecture.ports.PositionDeserializer;
import software.ulpgc.chess.architecture.ports.PositionSerializer;
import software.ulpgc.chess.architecture.domain.rules.DifferentSquareRule;
import software.ulpgc.chess.architecture.domain.rules.GameReferee;
import software.ulpgc.chess.infrastructure.adapters.FEN.*;
import software.ulpgc.chess.infrastructure.adapters.PGN.PgnGameSerializer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GameRulesTest {
    private final PositionDeserializer fen = new FenPositionDeserializer(new FenBoardDeserializer(), new FenStateDeserializer());

    private Game parse(String position) {
        return new Game(fen.deserialize(position));
    }

    private static Game play(Game game, String... moves) {
        for (String uci : moves) game = new MoveAction(game).execute(Move.fromUci(uci));
        return game;
    }

    @Test void foolsMateIsCheckmate() {
        Game game = new Game();
        game = play(game, "f2f3", "e7e5", "g2g4", "d8h4");
        assertThat(new GameReferee(game).status()).isEqualTo(GameStatus.CHECKMATE);
    }

    @Test void pawnGivesCheckDiagonally() {
        assertThat(new GameReferee(parse("4k3/8/8/8/8/8/3p4/4K3 w - - 0 1")).isInCheck()).isTrue();
    }

    @Test void kingsideCastlingMovesRook() {
        Game game = parse("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1");
        game = play(game, "e1g1");
        assertThat(game.board().pieceAt(Square.from("g1"))).isEqualTo(Piece.WhiteKing);
        assertThat(game.board().pieceAt(Square.from("f1"))).isEqualTo(Piece.WhiteRook);
    }

    @Test void cannotCastleThroughAttackedSquare() {
        Game game = parse("r3k2r/8/8/8/8/8/5r2/R3K2R w KQkq - 0 1");
        assertThatThrownBy(() -> play(game, "e1g1")).isInstanceOf(InvalidMoveException.class);
    }

    @Test void cannotCastleAfterTheKingHasMoved() {
        Game game = play(parse("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1"), "e1f1", "a8b8", "f1e1", "b8a8");
        assertThatThrownBy(() -> play(game, "e1g1")).isInstanceOf(InvalidMoveException.class);
    }

    @Test void enPassantRemovesCapturedPawn() {
        Game game = parse("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1");
        game = play(game, "e5d6");
        assertThat(game.board().pieceAt(Square.from("d5"))).isNull();
    }

    @Test void pawnPromotesToTheChosenPiece() {
        Game game = parse("4k3/P7/8/8/8/8/8/4K3 w - - 0 1");
        game = play(game, "a7a8n");
        assertThat(game.board().pieceAt(Square.from("a8"))).isEqualTo(Piece.WhiteKnight);
    }

    @Test void kingAndBishopVsKingIsDraw() {
        assertThat(new GameReferee(parse("4k3/8/8/8/8/8/8/4KB2 w - - 0 1")).status()).isEqualTo(GameStatus.INSUFFICIENT_MATERIAL);
    }

    @Test void stalemateWhenTheKingCannotMoveButIsNotInCheck() {
        assertThat(new GameReferee(parse("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")).status()).isEqualTo(GameStatus.STALEMATE);
    }

    @Test void repeatingThePositionThreeTimesIsDraw() {
        Game game = new Game();
        game = play(game, "g1f3", "g8f6", "f3g1", "f6g8", "g1f3", "g8f6", "f3g1", "f6g8");
        assertThat(new GameReferee(game).status()).isEqualTo(GameStatus.THREEFOLD_REPETITION);
    }

    @Test void hundredHalfMovesWithoutCaptureOrPawnIsDraw() {
        Game game = new Game(fen.deserialize("4k3/8/8/8/8/8/8/R3K3 w - - 99 80"));
        game = play(game, "a1a2");
        assertThat(new GameReferee(game).status()).isEqualTo(GameStatus.FIFTY_MOVE_RULE);
    }

    @Test void cannotCastleWithoutARookInTheCorner() {
        Game game = parse("4k3/8/8/8/8/8/8/4K3 w KQ - 0 1");
        assertThatThrownBy(() -> play(game, "e1g1")).isInstanceOf(InvalidMoveException.class);
    }

    @Test void invalidSquareThrows() {
        assertThatThrownBy(() -> Square.from("z9")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Move.fromUci("g1i2")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test void pawnCannotPromoteToKingOrPawn() {
        assertThatThrownBy(() -> Move.fromUci("a7a8k")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Move.fromUci("a7a8p")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test void originAndTargetMustBeDifferent() {
        assertThatThrownBy(() -> play(new Game(), "e2e2")).isInstanceOf(InvalidMoveException.class);
        assertThat(new DifferentSquareRule().isLegal(Move.fromUci("e2e2"))).isFalse();
    }

    @Test void pawnsCannotMoveBackwards() {
        Game game = parse("4k3/8/8/8/4P3/3p4/8/4K3 w - - 0 1");
        assertThat(new GameReferee(game).legalTargets(Square.from("e4"))).containsExactly(Square.from("e5"));
    }

    /** Posición conocida ("Kiwipete") con enroques, clavadas y capturas: tiene exactamente 48 jugadas legales. */
    @Test void countsTheLegalMovesOfAKnownPosition() {
        Game game = parse("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1");
        assertThat(game.board().pieces().keySet().stream().mapToInt(from -> new GameReferee(game).legalTargets(from).size()).sum()).isEqualTo(48);
    }

    private static String pgn(Game game) {
        PositionSerializer positions = new FenPositionSerializer(new FenBoardSerializer(), new FenStateSerializer());
        return new PgnGameSerializer(positions).serialize(game);
    }

    @Test void writesCheckmateInPgn() {
        Game game = new Game();
        game = play(game, "f2f3", "e7e5", "g2g4", "d8h4");
        assertThat(pgn(game)).contains("[Result \"0-1\"]").endsWith("\n\n1. f3 e5 2. g4 Qh4# 0-1\n").doesNotContain("FEN");
    }

    @Test void writesCapturesCastlingAndEnPassantInPgn() {
        Game game = new Game();
        game = play(game, "e2e4", "a7a6", "e4e5", "d7d5", "e5d6", "c7d6", "g1f3", "b8c6", "f1b5", "a6b5", "e1g1");
        assertThat(pgn(game)).contains("1. e4 a6 2. e5 d5 3. exd6 cxd6 4. Nf3 Nc6 5. Bb5 axb5 6. O-O *");
    }

    @Test void writesPromotionAndStartingPositionInPgn() {
        Game game = parse("4k3/8/8/8/8/8/p7/4K3 b - - 0 7");
        game = play(game, "a2a1q");
        assertThat(pgn(game)).contains("[SetUp \"1\"]\n[FEN \"4k3/8/8/8/8/8/p7/4K3 b - - 0 7\"]\n").contains("7... a1=Q+ *");
    }

    @Test void saysWhichPieceMovesInPgnWhenSeveralCould() {
        Game byFile = parse("4k3/8/8/8/8/8/4K3/R6R w - - 0 1");
        byFile = play(byFile, "a1d1");
        assertThat(pgn(byFile)).contains("1. Rad1 *");
        Game byRank = parse("4k3/8/8/R7/8/8/4K3/R7 w - - 0 1");
        byRank = play(byRank, "a1a3");
        assertThat(pgn(byRank)).contains("1. R1a3 *");
    }
}
