package tests;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.frontend.architecture.application.LiveGame;
import software.ulpgc.frontend.architecture.model.PieceType;
import software.ulpgc.frontend.architecture.model.Room;
import software.ulpgc.frontend.architecture.model.Side;
import software.ulpgc.frontend.infrastructure.mock.MockBackend;

import static org.assertj.core.api.Assertions.assertThat;

/** La partida en vivo con MockBackend, sin red ni páginas. */
class LiveGameTest {
    private final MockBackend backend = new MockBackend(0);
    private final FakeView view = new FakeView();
    private final LiveGame game = new LiveGame(backend, "MOCK");

    @BeforeEach void openARoomAndEnter() {
        backend.open();
        String matchId = backend.find("MOCK").matchId();
        game.enter(backend, backend.match(matchId).gameId(), view);
    }

    @Test void theHostPlaysWhiteAndMovesFirst() {
        assertThat(game.bottomSide()).isEqualTo(Side.WHITE);
        assertThat(game.isMyTurn()).isTrue();
    }

    @Test void selectsAPieceAndMovesIt() {
        game.select("e2");
        assertThat(game.selected()).isEqualTo("e2");
        game.select("e4");
        assertThat(game.position().pieceAt("e4")).isEqualTo('P');
        assertThat(game.state().history()).hasSize(2).startsWith("e2e4"); // el rival ya ha contestado
        assertThat(game.selected()).isNull();
    }

    @Test void doesNotSelectRivalPiecesOrEmptySquares() {
        game.select("e7");
        assertThat(game.selected()).isNull();
        game.select("e5");
        assertThat(game.selected()).isNull();
    }

    @Test void asksForThePieceWhenAPawnReachesTheLastRow() {
        game.select("a2");
        game.select("a8");
        assertThat(game.isPromoting()).isTrue();
        assertThat(game.state().history()).isEmpty(); // aún no ha movido
        game.promote("N");
        assertThat(game.position().pieceAt("a8")).isEqualTo('N');
        assertThat(game.state().history()).startsWith("a2a8n");
    }

    @Test void aCaptureGivesAdvantage() {
        game.select("d1");
        game.select("d8");
        assertThat(game.state().capturedBy(Side.WHITE)).containsExactly(PieceType.QUEEN);
        assertThat(game.state().advantage(Side.WHITE)).isEqualTo(9);
        assertThat(game.state().advantage(Side.BLACK)).isEqualTo(-9);
    }

    @Test void resigningLosesAndClosesTheRoom() throws InterruptedException {
        game.resign();
        assertThat(game.state().winner()).isEqualTo(Side.BLACK);
        for (int i = 0; i < 100 && backend.find("MOCK").status() != Room.Status.FINISHED; i++) Thread.sleep(20);
        assertThat(backend.find("MOCK").status()).isEqualTo(Room.Status.FINISHED); // se cierra en segundo plano
    }

    @Test void anErrorBeforeJoiningMeansRejected() {
        LiveGame other = new LiveGame(backend, null);
        FakeView otherView = new FakeView();
        other.enter((gameId, listener) -> {
            listener.onError("Sesión no válida");
            return null;
        }, "partida", otherView);
        assertThat(otherView.rejected).isEqualTo("Sesión no válida");
        assertThat(otherView.error).isNull();
    }

    private static class FakeView implements LiveGame.View {
        String error, rejected;

        public void showState(boolean newMove) {}
        public void showSelection() {}
        public void showError(String message) { error = message; }
        public void showRejected(String message) { rejected = message; }
    }
}
