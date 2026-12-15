package software.ulpgc.frontend.architecture.ports;

/** Live games: what is sent goes through the connection; what the server sends arrives at the {@link GameListener}. */
public interface LiveGames {
    GameConnection connect(String gameId, GameListener listener);
}
