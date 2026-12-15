package software.ulpgc.frontend.architecture.ports;

public interface GameConnection {
    void askLegalMoves(String from);

    /** @param promotion "Q", "R", "B" or "N"; null if the move is not a promotion */
    void move(String from, String to, String promotion);

    void resign();

    void close();
}
