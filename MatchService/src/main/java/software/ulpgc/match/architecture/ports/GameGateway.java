package software.ulpgc.match.architecture.ports;

/** Puerto hacia GameService. */
public interface GameGateway {
    /** Crea una partida nueva y devuelve su id. */
    String createGame();
}
