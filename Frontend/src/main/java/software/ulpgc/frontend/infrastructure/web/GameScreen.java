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
 * The game a user has open in the browser. When something changes, it sends the new fragments of the page
 * over SSE (Server-Sent Events: a connection through which the server can write to the browser at any time).
 * The lock is always {@code game}, so every update is sent with a consistent state and in order.
 */
class GameScreen implements LiveGame.View {
    /** Time allowed to reload the page without losing the game; after that, the game is abandoned. */
    private static final int SECONDS_TO_RECONNECT = 10;
    private static final ScheduledExecutorService TIMER =
            Executors.newScheduledThreadPool(2, Thread.ofPlatform().daemon().factory());

    private final LiveGame game;
    private final GamePage page;
    private final Set<SseClient> browsers = ConcurrentHashMap.newKeySet(); // one per tab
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

    /** The browser has opened the page: everything is sent to it. */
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

    /** Every second: updates the clocks or, if the user has closed the page, abandons the game. */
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

    // ---------- What the game requests (LiveGame.View), always holding the lock on game ----------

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
