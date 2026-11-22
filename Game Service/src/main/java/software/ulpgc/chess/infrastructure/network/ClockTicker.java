package software.ulpgc.chess.infrastructure.network;

import software.ulpgc.chess.architecture.application.LiveGameService;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Dispara cada segundo el avance del reloj de las partidas en vivo. */
public class ClockTicker {
    private final LiveGameService liveGames;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "chess-clock");
        thread.setDaemon(true);
        return thread;
    });

    public ClockTicker(LiveGameService liveGames) {
        this.liveGames = liveGames;
    }

    public void start() {
        scheduler.scheduleAtFixedRate(this::tick, 1, 1, TimeUnit.SECONDS);
    }

    private void tick() {
        try {
            liveGames.tick();
        } catch (RuntimeException e) {
            e.printStackTrace(); // una excepción no debe parar el reloj
        }
    }
}
