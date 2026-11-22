package tests;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.exception.SeatTakenException;
import software.ulpgc.chess.architecture.model.Color;
import software.ulpgc.chess.architecture.model.PieceType;
import software.ulpgc.chess.architecture.model.Square;
import software.ulpgc.chess.architecture.model.StoredGame;
import software.ulpgc.chess.architecture.model.live.EndReason;
import software.ulpgc.chess.architecture.model.live.LiveGame;
import software.ulpgc.chess.architecture.model.live.Players;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Reglas de la sesión en vivo: asientos según el Match, turnos, reloj, rendición, abandono y persistencia. */
class LiveGameTest {
    private static final Players PLAYERS = new Players("ana", "bob");

    private static LiveGame started() {
        LiveGame game = new LiveGame("g1", PLAYERS, 300);
        game.join("conn-ana", "ana");
        game.join("conn-bob", "bob");
        return game;
    }

    private static void play(LiveGame game, Color color, String from, String to) {
        game.play(color, Square.from(from), Square.from(to), null);
    }

    @Test void seatsEachUserInTheColorOfTheMatch() {
        LiveGame game = new LiveGame("g1", PLAYERS, 300);
        assertThat(game.join("c1", "bob")).contains(Color.BLACK);
        assertThat(game.isStarted()).isFalse();
        assertThat(game.join("c2", "ana")).contains(Color.WHITE);
        assertThat(game.isStarted()).isTrue();
    }

    @Test void otherUsersAreSpectators() {
        LiveGame game = started();
        assertThat(game.join("c3", "carla")).isEmpty();
        assertThat(game.colorOf("c3")).isEmpty();
        assertThat(game.participants()).contains("conn-ana", "conn-bob", "c3");
        assertThat(game.leave("c3")).isFalse(); // un espectador que se va no termina nada
        assertThat(game.isOver()).isFalse();
    }

    @Test void samePlayerCannotConnectTwice() {
        LiveGame game = started();
        assertThatThrownBy(() -> game.join("otra-ventana", "ana")).isInstanceOf(SeatTakenException.class);
    }

    @Test void cannotMoveBeforeOpponentConnects() {
        LiveGame game = new LiveGame("g1", PLAYERS, 300);
        game.join("conn-ana", "ana");
        assertThatThrownBy(() -> play(game, Color.WHITE, "e2", "e4"))
                .isInstanceOf(InvalidMoveException.class).hasMessageContaining("Esperando");
    }

    @Test void rejectsMoveOutOfTurn() {
        LiveGame game = started();
        assertThatThrownBy(() -> play(game, Color.BLACK, "e7", "e5"))
                .isInstanceOf(InvalidMoveException.class).hasMessage("No es tu turno.");
    }

    @Test void recordsHistoryAndCaptures() {
        LiveGame game = started();
        play(game, Color.WHITE, "e2", "e4");
        play(game, Color.BLACK, "d7", "d5");
        play(game, Color.WHITE, "e4", "d5");

        assertThat(game.history()).containsExactly("e2e4", "d7d5", "e4d5");
        assertThat(game.capturedBy(Color.WHITE)).containsExactly(PieceType.PAWN);
        assertThat(game.lastCapture()).hasValueSatisfying(c -> assertThat(c.square().notation()).isEqualTo("d5"));
    }

    @Test void enPassantCaptureReportsTheRealSquare() {
        LiveGame game = started();
        play(game, Color.WHITE, "e2", "e4");
        play(game, Color.BLACK, "a7", "a6");
        play(game, Color.WHITE, "e4", "e5");
        play(game, Color.BLACK, "d7", "d5");
        play(game, Color.WHITE, "e5", "d6");

        assertThat(game.lastCapture()).hasValueSatisfying(c -> assertThat(c.square().notation()).isEqualTo("d5"));
    }

    @Test void resignGivesTheWinToTheOpponentAndIsPersisted() {
        LiveGame game = started();
        assertThat(game.resign(Color.WHITE)).isTrue();
        assertThat(game.status()).isEqualTo("RESIGNED");
        assertThat(game.winner()).contains(Color.BLACK);
        assertThat(game.snapshot().endReason()).isEqualTo(EndReason.RESIGNED);
        assertThat(game.snapshot().winner()).isEqualTo(Color.BLACK);
    }

    @Test void leavingAStartedGameIsAbandonment() {
        LiveGame game = started();
        assertThat(game.leave("conn-bob")).isTrue();
        assertThat(game.status()).isEqualTo("ABANDONED");
        assertThat(game.winner()).contains(Color.WHITE);
        game.leave("conn-ana");
        assertThat(game.isEmpty()).isTrue();
    }

    @Test void runningOutOfTimeEndsTheGame() {
        LiveGame game = new LiveGame("g1", PLAYERS, 2);
        game.join("conn-ana", "ana");
        game.join("conn-bob", "bob");
        assertThat(game.tick()).isFalse();
        assertThat(game.tick()).isTrue();
        assertThat(game.status()).isEqualTo("TIMEOUT");
        assertThat(game.winner()).contains(Color.BLACK);
    }

    @Test void legalTargetsOnlyOnYourTurn() {
        LiveGame game = started();
        assertThat(game.legalTargets(Color.WHITE, Square.from("e2")))
                .extracting(Square::notation).containsExactlyInAnyOrder("e3", "e4");
        assertThat(game.legalTargets(Color.BLACK, Square.from("e7"))).isEmpty();
    }

    @Test void resumesFromStoredMovesIncludingPromotion() {
        LiveGame game = started();
        for (String uci : List.of("h2h4", "g7g5", "h4g5", "h7h6", "g5h6", "a7a6", "h6h7", "a6a5")) {
            Color turn = game.turn();
            game.play(turn, Square.from(uci.substring(0, 2)), Square.from(uci.substring(2, 4)), null);
        }
        game.play(Color.WHITE, Square.from("h7"), Square.from("g8"), PieceType.QUEEN); // hxg8=D
        StoredGame stored = game.snapshot();
        assertThat(stored.moves()).last().isEqualTo("h7g8q");

        LiveGame resumed = LiveGame.resume(stored, PLAYERS, 300);
        assertThat(resumed.history()).isEqualTo(stored.moves());
        assertThat(resumed.board()).isEqualTo(game.board());
        assertThat(resumed.capturedBy(Color.WHITE)).isEqualTo(game.capturedBy(Color.WHITE));
        assertThat(resumed.isStarted()).isFalse(); // hay que volver a conectarse los dos
    }

    @Test void resumesAGameThatEndedOffBoard() {
        StoredGame stored = new StoredGame("g1", List.of("e2e4"), EndReason.TIMEOUT, Color.WHITE);
        LiveGame resumed = LiveGame.resume(stored, PLAYERS, 300);
        assertThat(resumed.isOver()).isTrue();
        assertThat(resumed.status()).isEqualTo("TIMEOUT");
        assertThat(resumed.winner()).contains(Color.WHITE);
    }
}
