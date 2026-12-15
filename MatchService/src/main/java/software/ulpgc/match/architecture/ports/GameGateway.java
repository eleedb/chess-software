package software.ulpgc.match.architecture.ports;

/** Port to GameService. */
public interface GameGateway {
    /** Creates a new game and returns its id. */
    String createGame();
}
