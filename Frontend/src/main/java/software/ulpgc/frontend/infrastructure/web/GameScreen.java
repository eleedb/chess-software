package software.ulpgc.frontend.infrastructure.web;

import io.javalin.http.sse.SseClient;
import software.ulpgc.frontend.architecture.application.LiveGame;
import software.ulpgc.frontend.architecture.application.PlayerNames;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * La partida que un usuario tiene abierta en el navegador. Cuando algo cambia, envía los trozos nuevos de la página
 * por SSE (Server-Sent Events: una conexión por la que el servidor puede escribir al navegador cuando quiera).
 * El candado es siempre {@code game}, así cada envío sale con un estado coherente y en orden.
 */
class GameScreen implements LiveGame.View {
    /** Tiempo para recargar la página sin perder la partida; pasado ese tiempo, se abandona. */
    private static final int SECONDS_TO_RECONNECT = 10;
    private static final ScheduledExecutorService TIMER =
            Executors.newScheduledThreadPool(2, Thread.ofPlatform().daemon().factory());

    private final LiveGame game;
    private final GamePage page;
    private final Set<SseClient> browsers = ConcurrentHashMap.newKeySet(); // una por pestaña
    private final ScheduledFuture<?> everySecond;
    private int secondsAlone;
    private String rejection;
    private volatile boolean closed;

    GameScreen(LiveGame game, PlayerNames names) {
        this.game = game;
        this.page = new GamePage(game, names);
        this.everySecond = TIMER.scheduleAtFixedRate(this::tick, 1, 1, TimeUnit.SECONDS);
    }

    LiveGame game() {
        return game;
    }

    boolean isClosed() {
        return closed;
    }

    /** El navegador ha abierto la página: se le envía todo lo que hay. */
    void connect(SseClient browser) {
        browser.keepAlive();
        browser.onClose(() -> browsers.remove(browser));
        synchronized (game) {
            browsers.add(browser);
            if (rejection != null) browser.sendEvent(GamePage.rejected(rejection));
            else if (game.state() != null) browser.sendEvent(page.state(false));
        }
    }

    void close() {
        closed = true;
        everySecond.cancel(false);
        game.leave();
        browsers.forEach(SseClient::close);
    }

    /** Cada segundo: actualiza los relojes o, si el usuario ha cerrado la página, abandona la partida. */
    private void tick() {
        synchronized (game) {
            if (game.state() != null) send(page.clocks());
            secondsAlone = browsers.isEmpty() ? secondsAlone + 1 : 0;
            if (secondsAlone > SECONDS_TO_RECONNECT) close();
        }
    }

    private void send(String html) {
        for (SseClient browser : browsers) browser.sendEvent(html);
    }

    // ---------- Lo que pide la partida (LiveGame.View), siempre con el candado de game ----------

    @Override
    public void showState(boolean newMove) {
        send(page.state(newMove));
    }

    @Override
    public void showSelection() {
        send(page.selection());
    }

    @Override
    public void showError(String message) {
        send(GamePage.error(message));
    }

    @Override
    public void showRejected(String message) {
        rejection = message;
        send(GamePage.rejected(message));
    }
}
