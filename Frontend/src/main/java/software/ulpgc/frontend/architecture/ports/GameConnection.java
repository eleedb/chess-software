package software.ulpgc.frontend.architecture.ports;

public interface GameConnection {
    void askLegalMoves(String from);

    /** @param promotion "Q", "R", "B" o "N"; null si el movimiento no es una coronación */
    void move(String from, String to, String promotion);

    void resign();

    void close();
}
