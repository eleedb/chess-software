package software.ulpgc.frontend.infrastructure.web;

import software.ulpgc.frontend.architecture.application.LiveGame;
import software.ulpgc.frontend.architecture.application.Lobby;
import software.ulpgc.frontend.architecture.application.PlayerNames;
import software.ulpgc.frontend.architecture.model.User;
import software.ulpgc.frontend.architecture.ports.Accounts;
import software.ulpgc.frontend.architecture.ports.LiveGames;
import software.ulpgc.frontend.architecture.ports.Rooms;
import software.ulpgc.frontend.infrastructure.web.Html.Message;

/** Lo que se recuerda de cada navegador entre una página y la siguiente. */
public class UserSession {
    private final Accounts accounts;
    private final Rooms rooms;
    private final LiveGames games;
    private final PlayerNames names;
    private final Lobby lobby;

    private volatile User user;
    private volatile String theme = "t-green";
    private volatile String waitingRoom;
    private volatile GameScreen screen;
    private volatile Message message;

    public UserSession(Accounts accounts, Rooms rooms, LiveGames games) {
        this.accounts = accounts;
        this.rooms = rooms;
        this.games = games;
        this.names = new PlayerNames(accounts);
        this.lobby = new Lobby(rooms, names);
    }

    Accounts accounts() { return accounts; }
    Lobby lobby() { return lobby; }
    User user() { return user; }
    String theme() { return theme; }
    String waitingRoom() { return waitingRoom; }

    void login(User user) { this.user = user; }
    void useTheme(String theme) { this.theme = theme; }
    void waitIn(String roomCode) { this.waitingRoom = roomCode; }

    void logout() {
        exitGame();
        user = null;
        waitingRoom = null;
    }

    // ---------- Partida abierta ----------

    /** La partida abierta, o null si no hay ninguna. */
    GameScreen screen() {
        return screen == null || screen.isClosed() ? null : screen;
    }

    synchronized void enterGame(String gameId, String roomCode) {
        exitGame();
        waitingRoom = null;
        LiveGame game = new LiveGame(rooms, roomCode);
        GameScreen newScreen = new GameScreen(game, names);
        game.enter(games, gameId, newScreen);
        screen = newScreen;
    }

    synchronized void exitGame() {
        if (screen() != null) screen.close();
        screen = null;
    }

    // ---------- Avisos ----------

    void show(String text, boolean ok) {
        message = new Message(text, ok);
    }

    /** El aviso pendiente, que se enseña una sola vez. */
    Message takeMessage() {
        Message pending = message;
        message = null;
        return pending;
    }
}
