package software.ulpgc.chess.architecture.model;

public enum GameStatus {
    ONGOING, CHECKMATE, STALEMATE, INSUFFICIENT_MATERIAL, FIFTY_MOVE_RULE, THREEFOLD_REPETITION;

    public boolean isDraw() { return this != ONGOING && this != CHECKMATE; }
}
