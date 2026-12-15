package software.ulpgc.frontend.architecture.ports;

/** Partidas en vivo: lo que se envía va por la conexión y lo que llega del servidor, por el {@link GameListener}. */
public interface LiveGames {
    GameConnection connect(String gameId, GameListener listener);
}
